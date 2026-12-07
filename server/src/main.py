#  This file is part of Invision Archive Tools (IAT).
#
#  Copyright (C) 2025 Mark Fisher
#
#  This program is free software: you can redistribute it and/or modify
#  it under the terms of the GNU General Public License as published by
#  the Free Software Foundation, either version 3 of the License, or
#  (at your option) any later version.
#
#  This program is distributed in the hope that it will be useful,
#  but WITHOUT ANY WARRANTY; without even the implied warranty of
#  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
#  GNU General Public License for more details.
#
#  You should have received a copy of the GNU General Public License
#  along with this program. If not, see https://www.gnu.org/licenses/.

import ssl
import certifi
import urllib.request

# Save original
_original_urlopen = urllib.request.urlopen

# Custom SSL context with certifi CA
_certifi_context = ssl.create_default_context(cafile=certifi.where())

# Monkey-patch urlopen to always use certifi context
def patched_urlopen(*args, **kwargs):
    if 'context' not in kwargs:
        kwargs['context'] = _certifi_context
    return _original_urlopen(*args, **kwargs)

urllib.request.urlopen = patched_urlopen

import sys
import uuid
import threading
from . import util
from . import file_tree
from pathlib import Path
import undetected_chromedriver
from . import shared_constants
from .worker import ic_worker
from .worker.v4 import messenger_worker
from .worker.v4 import topic_worker
from . import proto_model
from .worker.ic import get_ic_by_version, validate_version
from .worker.options import LaunchOptions

DEBUG = False
SINGLE_WORKER = False

WORKER_VERSION_MAP = {
    shared_constants.WorkerType.MESSENGER_WORKER: {
        4: messenger_worker.MessengerWorkerV4,
        5: None # FIXME
    },
    shared_constants.WorkerType.TOPIC_WORKER: {
        4: topic_worker.TopicWorkerV4,
        5: None
    },
    shared_constants.WorkerType.FORUM_WORKER: {
        4: None,
        5: None
    },
    shared_constants.WorkerType.BLOG_WORKER: {
        4: None,
        5: None
    },
}

def get_worker_spec_by_class(worker_class):
    for worker_type, version_map in WORKER_VERSION_MAP.items():
        # Sanity check
        assert type(version_map) is dict, "version_map must be a dictionary"
        for version, cls in version_map.items():
            if cls == worker_class:
                return {"type": worker_type, "version": version}
    return None

ACTIVE_WORKERS = dict()
ACTIVE_WORKERS_LOCK = threading.Lock()

CREDENTIAL_KEY = None
LAUNCH_OPTIONS: LaunchOptions = None

def process_client_packet(packet: proto_model.ClientPacket) -> bool:
    global CREDENTIAL_KEY, LAUNCH_OPTIONS

    """
    Returns true if server should terminate
    """
    # Process client command
    if packet.shared_action == proto_model.ClientSA.DISPATCH_WORKER:
        dispatch_worker(packet)

    elif packet.shared_action == proto_model.ClientSA.LOAD_FROM_SPEC:
        input_dir = Path(packet.data["input_dir"])
        assert not input_dir.is_absolute(), "input_dir cannot be absolute"
        # Make relative to EXPORT_PATH
        input_dir = file_tree.EXPORT_PATH / input_dir
        # Assert exists
        assert input_dir.exists(), "input_dir does not exist"
        # Dispatch from spec (load from input_dir)
        dispatch_worker(packet, spec_input_dir=input_dir)

    elif packet.shared_action == proto_model.ClientSA.REFRESH_WORKER:
        _worker = get_worker_by_uuid(packet.worker_id)
        if _worker is None:
            return False
        # Obtain stored refresh spec from worker
        r_spec = _worker.get_stored_refresh_spec()
        if r_spec is None:
            util.log(util.LogLevel.WARNING, "Worker UUID " + packet.worker_id + " has no stored refresh spec. Cannot refresh.")
            return False
        # clone before worker shutdown
        input_dir = Path(_worker.output_dir)
        # Shutdown worker (thread joined to main), do NOT remove from ACTIVE_WORKERS (callback=False)
        terminate_worker(packet.worker_id, callback=False, refreshing=True)
        # Dispatch from spec with existing UUID (load from spec)
        dispatch_worker(packet=None, spec_input_dir=input_dir, existing_uuid=packet.worker_id)

    elif packet.shared_action == proto_model.ClientSA.STATE_INPUT:
        _worker = get_worker_by_uuid(packet.worker_id)
        if _worker is None:
            return False
        # Update client object
        _worker.set_client_object(packet.data["client_object"])
        pass
    elif packet.shared_action == proto_model.ClientSA.CREDENTIAL_LOADED:
        CREDENTIAL_KEY = packet.data["key"]
        util.log(util.LogLevel.INFO, "Updated credential.")
    elif packet.shared_action == proto_model.ClientSA.UPDATE_LAUNCH_OPTIONS:
        LAUNCH_OPTIONS = LaunchOptions(packet.data["options"])
        util.log(util.LogLevel.INFO, "Updated launch options.")
    elif packet.shared_action == proto_model.ClientSA.ARCHIVE_EXPORTED:
        _worker = get_worker_by_uuid(packet.worker_id)
        if _worker is None:
            return False
        _worker._on_exported()
    elif packet.shared_action == proto_model.ClientSA.DISPATCH_SUBSEQUENT:
        _worker = get_worker_by_uuid(packet.worker_id)
        if _worker is None:
            return False
        _worker._dispatch_subsequent()
    elif packet.shared_action == proto_model.ClientSA.TERMINATE_WORKER:
        terminate_worker(packet.worker_id)
    elif packet.shared_action == proto_model.ClientSA.TERMINATE:
        return True
    return False

def dispatch_worker(packet: proto_model.ClientPacket, spec_input_dir=None, existing_uuid=None):
    """
    Dispatches a new worker based on packet data for type and version.
    The spec_input_dir is used if you are starting a worker from a saved spec.
    The existing_uuid is used if you are refreshing a worker (restarting ChromeDriver) and want to keep the same UUID.
    """

    _ic = None
    _version = None
    _worker_type = None

    r_spec = None
    if spec_input_dir is not None:
        r_spec = ic_worker.ICWorker.load_refresh_spec(spec_input_dir)
        assert r_spec is not None, "Failed to load refresh spec from " + str(spec_input_dir)
        _ic = r_spec.ic
        _worker_type = r_spec.worker_type
        _version = r_spec.ic.get_version_number()
    else:
        ic = packet.data["ic"]

        version = ic["version"]
        validate_version(version)
        _version = int(version)

        # Initialize IC
        _ic = get_ic_by_version(ic["version"])(ic["root_url"])
        # worker type
        _worker_type = shared_constants.WorkerType[packet.data["worker_type"]]

    ## DEBUG ##
    util.log(util.LogLevel.INFO, "Root URL: " + str(_ic.root_url))

    _uuid = None
    _worker = None
    
    if DEBUG and SINGLE_WORKER:
        # Fixed value for convenience
        _uuid = "ae2b7ad4-66c1-4118-8aba-8445b272d997"
    else:
        _uuid = str(uuid.uuid4())

    # for REFRESH client cmd it is desired to keep the same UUID instead of resetting
    if spec_input_dir is not None and existing_uuid is not None:
        _uuid = existing_uuid
    else: # do NOT relay if existing_uuid is provided, as it is already known to the client
        # Relay NEW worker uuid back to client
        proto_model.write_packet(proto_model.ServerPacket(worker_id=None, shared_action=proto_model.ServerSA.UUID_AVAILABLE)
                            .add_data("uuid", _uuid))

    # Construct worker from spec or from fresh start
    if spec_input_dir is not None:
        ## Load from spec
        
        # Determine class
        worker_class: ic_worker.ICWorker = WORKER_VERSION_MAP[_worker_type][_version]
        
        # If REFRESH packet invoked this method, this argument was included
        refreshing = existing_uuid is not None
        _worker = worker_class.load_from_spec(_uuid, _ic, r_spec, spec_input_dir, refreshing=refreshing, launch_options=LAUNCH_OPTIONS, credential_key=CREDENTIAL_KEY)
    else:
        _worker: ic_worker.ICWorker = WORKER_VERSION_MAP[_worker_type][_version](_uuid, _ic, launch_options=LAUNCH_OPTIONS, credential_key=CREDENTIAL_KEY)

    if spec_input_dir is not None and existing_uuid is not None:
        # Refreshing worker, do NOT remove from ACTIVE_WORKERS on shutdown
        def _on_shutdown():
            util.log(util.LogLevel.INFO, "Worker UUID " + _uuid + " (refreshed) shutdown successfully.")
        _worker.on_shutdown = _on_shutdown
    else:
        # Fixed value
        static_uuid = _uuid
        def _on_shutdown():
            # remove from list
            with ACTIVE_WORKERS_LOCK:
                ACTIVE_WORKERS.pop(static_uuid, None)
            util.log(util.LogLevel.INFO, "Worker UUID " + static_uuid + " shutdown successfully.")
        # Remove worker from active group on exit
        _worker.on_shutdown = _on_shutdown
    
    # Add to active group
    with ACTIVE_WORKERS_LOCK:
        ACTIVE_WORKERS[_uuid] = _worker

    # Start worker
    _worker.start()


def terminate_worker(uuid, callback: bool=True, refreshing: bool=False):
    _worker = get_worker_by_uuid(uuid)
    if _worker is None:
        return False
    try:
        _worker.shutdown(callback=callback, refreshing=refreshing)
        _worker.join()
    except:
        util.log(util.LogLevel.WARNING, "Error shutting down worker: ", error_trace=True)

def get_worker_by_uuid(uuid: str) -> ic_worker.ICWorker:
    if uuid is None:
        return None
    with ACTIVE_WORKERS_LOCK:
        if ACTIVE_WORKERS.__contains__(uuid):
            return ACTIVE_WORKERS[uuid]
    util.log(util.LogLevel.WARNING, "Attempted to access non-existent worker (uuid: " + str(uuid) + ")")
    return None

def main(args: list[str]):
    global DEBUG, SINGLE_WORKER, CREDENTIAL_KEY

    # Parse command-line arguments
    if "--debug" in args:
        DEBUG = True
        util.DEBUG = True

    if "--single-worker" in args:
        SINGLE_WORKER = True

    certifi_path = certifi.where()
    if certifi_path is not None:
        util.log(util.LogLevel.INFO, "CERTIFI location: " + certifi_path)
    else:
        util.log(util.LogLevel.WARNING, "CERTIFI not found in server installation.")
    chrome_path = undetected_chromedriver.find_chrome_executable()
    if chrome_path is not None:
        util.log(util.LogLevel.INFO, "Default Chrome path: " + chrome_path)
    else:
        util.log(util.LogLevel.WARNING, "Chrome not present on this system.")

    util.log(util.LogLevel.INFO, "IAT server started successfully.")
    if DEBUG:
        util.log(util.LogLevel.INFO, "Debug mode is enabled.")
    util.log(util.LogLevel.INFO, "Waiting for client commands...")

    # Main loop
    for line in sys.stdin:
        try:
            packet = proto_model.ClientPacket(line)
            if process_client_packet(packet):
                break
        except:
            util.log(util.LogLevel.WARNING, "Failed to deconstruct client packet: ", error_trace=True)

    CREDENTIAL_KEY = None

    util.log(util.LogLevel.INFO, "Shutting down workers...")
    for worker_id in ACTIVE_WORKERS:
        worker: ic_worker.ICWorker = get_worker_by_uuid(worker_id)
        util.log(util.LogLevel.INFO, "KILLSIG >> " + worker_id)
        worker.shutdown(callback=False)
        worker.join()

