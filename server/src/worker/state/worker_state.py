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

from ... import shared_constants
from ... import serializable

class ButtonConfig(serializable.JSONSerializable):
    def __init__(self, text: str, shared_action: shared_constants.ButtonCallbackSA=shared_constants.ButtonCallbackSA.NONE, client_object=True):
        self.text = text
        self.shared_action = shared_action
        self.client_object = client_object # Default must be anything besides "None"

    def __serialize__(self):
        return {
            "text": self.text,
            "shared_action": self.shared_action,
            "client_object": self.client_object
        }

class ICWorkerState(serializable.JSONSerializable):
    def __init__(self, note: str, hint: str="", button_configs: list[ButtonConfig]=None, indeterminate=True, progressive=False):
        self.note = note
        self.hint = hint

        self.button_configs = button_configs
        self.indeterminate = indeterminate
        self.progressive = progressive

    def is_progressive(self):
        return self.progressive
    
    def __serialize__(self):
        return {
            "note": self.note,
            "hint": self.hint,
            "button_configs": self.button_configs,
            "indeterminate": self.indeterminate,
            "progressive": self.progressive
        }

class SharedState:
    def __init__(self):
        pass

    INITIALIZATION = ICWorkerState(note="Initializing... Please wait...", progressive=True)
    AUTH_REQUIRED = ICWorkerState(note="Please sign in to continue.",
                                  hint="Sign in on the browser before pressing 'Next'",
                                  button_configs=[ButtonConfig("Next")])
    VALIDATING_AUTH = ICWorkerState(note="Validating session...", progressive=True)
    AUTH_INVALID = ICWorkerState(note="Session invalid or interrupted. Try again.",
                                      button_configs=[ButtonConfig("Retry")])
    ARCHIVING = ICWorkerState(note="Archiving...",
                              hint="Please do not interfere with the browser.",
                              button_configs=[ButtonConfig("Refresh", shared_action=shared_constants.ButtonCallbackSA.REFRESH),
                                              ButtonConfig("Save & Quit", shared_action=shared_constants.ButtonCallbackSA.SAVE_AND_QUIT)],
                              indeterminate=False,
                              progressive=True)
    SESSION_INTERRUPTED = ICWorkerState(note="Session interrupted. Progress saved.",
                                        hint="This occurs when your computer locks/sleeps.",
                                     button_configs=[ButtonConfig("Refresh", shared_action=shared_constants.ButtonCallbackSA.REFRESH),
                                                     ButtonConfig("Quit", shared_action=shared_constants.ButtonCallbackSA.SAVE_AND_QUIT)])
    TIMEOUT_EXCEPTION = ICWorkerState(note="Operation timed out. Retry?",
                                      hint="The network or website may be slow.",
                                        button_configs=[ButtonConfig("Retry", shared_action=shared_constants.ButtonCallbackSA.REFRESH),
                                                         ButtonConfig("Quit", shared_action=shared_constants.ButtonCallbackSA.SAVE_AND_QUIT)])
    TIMEOUT_EXCEPTION_NO_R_SPEC = ICWorkerState(note="Operation timed out. Retry later.",
                                      hint="The network or website may be slow.",
                                      button_configs=[ButtonConfig("Quit", shared_action=shared_constants.ButtonCallbackSA.TERMINATE)])
    INTERNAL_EXCEPTION = ICWorkerState(note="An internal error occurred. Open log?",
                                       hint="Please notify the developer (Help -> Report Bug)",
                                       button_configs=[
                                           ButtonConfig("OK", shared_action=shared_constants.ButtonCallbackSA.OPEN_LOG),
                                           ButtonConfig("Close", shared_action=shared_constants.ButtonCallbackSA.TERMINATE)])
    RESULT_AVAILABLE = ICWorkerState(note="Operation completed successfully.",
                                     hint="Press the button to save the archive.",
                                     button_configs=[ButtonConfig("Export...", shared_action=shared_constants.ButtonCallbackSA.EXPORT_ARCHIVE)])