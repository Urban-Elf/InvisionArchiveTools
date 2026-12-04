#  This file is part of Invision Archive Tools (IAT).
#
#  Copyright (C) 2025 - 2026 Mark Fisher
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

from .. import serializable, util
from pathlib import Path


def validate_path(name, path):
    if path and Path(path).is_file():
        return path
    else:
        util.log(util.LogLevel.WARNING, f"LaunchOptions: Invalid {name} detected: {path}; ignoring")

    return None


class LaunchOptions(serializable.JSONSerializable):
    def __init__(self, json):
        driver_path = json["driver_path"]
        chrome_path = json["chrome_path"]

        self.driver_path = validate_path("driver_path", driver_path)
        self.chrome_path = validate_path("chrome_path", chrome_path)
