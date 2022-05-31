#!/usr/bin/env python
#
# Copyright 2021 - The Android Open Source Project
#
# Licensed under the Apache License, Version 2.0 (the',  help='License');
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an',  help='AS IS' BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.


import itertools
import logging
import os
import platform
import subprocess
from distutils.spawn import find_executable
from utils import AOSP_ROOT, run

try:
    import _winreg as winreg
except:
    # Winreg is a windows only thing..
    pass


def disable_debug_policy():
    try:
        with winreg.OpenKey(
            winreg.HKEY_LOCAL_MACHINE,
            r"SOFTWARE\Policies\Microsoft\Windows\Windows Error Reporting",
        ) as registry_key:
            winreg.SetValue(registry_key, "DontShowUI", 1)
    except:
        logging.error("Failed to retrieve, set status.")

    # Next clear out the just in time debuggers.
    todelete = [
        (r"SOFTWARE\Microsoft\Windows NT\CurrentVersion\AeDebug", "Debugger"),
        (
            r"SOFTWARE\Wow6432Node\Microsoft\Windows NT\CurrentVersion\AeDebug",
            "Debugger",
        ),
    ]
    for current_key, entry in todelete:
        try:
            # See https://docs.microsoft.com/en-us/visualstudio/debugger/debug-using-the-just-in-time-debugger?view=vs-2019#disable-just-in-time-debugging-from-the-windows-registry)
            with winreg.OpenKey(
                winreg.HKEY_LOCAL_MACHINE, current_key, 0, winreg.KEY_ALL_ACCESS
            ) as open_key:
                winreg.DeleteValue(open_key, entry)
        except:
            pass


# A class that is responsible for configuring the server when running the build.
class ServerConfig(object):

    # Cache servers for various platforms.
    TARGET_MAP = {
        "windows": "redis://34.145.83.254:443/1",
        "linux": "redis://34.145.83.254:443/2",
        "darwin": "redis://34.145.83.254:443/3",
    }

    def __init__(self, presubmit):
        self.presubmit = presubmit
        self.env = os.environ.copy()
        self.target = platform.system().lower()
        self.ccache = find_executable("ccache")
        self.sccache = find_executable(
            "sccache",
            os.path.join(
                AOSP_ROOT,
                "prebuilts",
                "android-emulator-build",
                "common",
                "sccache",
                "{}-x86_64".format(self.target),
            ),
        )

    def get_env(self):
        return self.env

    def __enter__(self):

        # On windows we do not want debug ui to be activated.
        if self.target == "windows":
            disable_debug_policy()

        self.env["SCCACHE_REDIS"] = ServerConfig.TARGET_MAP[self.target]
        # Never run ccache outside of presubmit, even if it might be available.
        if not self.presubmit:
            self.env["CCACHE_DISABLE"] = "True"
            logging.info("Disabling ccache.")
        else:
            # We cannot rely on mtime for compiler identification as the build bots
            # do a fresh checkout of the compiler.
            self.env["CCACHE_COMPILERCHECK"] = "string:%compiler% --version"
            if self.ccache:
                logging.info("Enabling ccache.")

        logging.info("USing %s", self.env["SCCACHE_REDIS"])
        if self.sccache:
            run([self.sccache, "-s"], self.env, "inf")
        return self

    def __exit__(self, exc_type, exc_value, tb):
        # We clear the cache in case of failures.
        if self.sccache:
            run([self.sccache, "-s"], self.env, "inf")
        if exc_type and exc_value:
            if self.ccache:
                logging.info("Clearing ccache.")
                subprocess.call([self.ccache, "-C"])
