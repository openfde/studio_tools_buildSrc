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

    def __in_gce(self):
        try:
          import requests
          r = requests.get("http://metadata.google.internal")
          return r.headers["Metadata-Flavor"] == "Google"
        except:
            logging.exception("Request failed")
            return False

    def __init__(self, presubmit):
        self.presubmit = presubmit
        self.env = os.environ.copy()
        self.target = platform.system().lower()
        search_dir = os.path.join(
            AOSP_ROOT,
            "prebuilts",
            "android-emulator-build",
            "common",
            "sccache",
            "{}-x86_64".format(self.target),
        )
        self.sccache = find_executable("sccache", search_dir)

    def get_env(self):
        return self.env

    def __enter__(self):

        # On windows we do not want debug ui to be activated.
        if self.target == "windows":
            disable_debug_policy()

        if self.__in_gce():
            logging.info("Using gs://emu-dev-development for sccache")
            self.env["SCCACHE_GCS_BUCKET"] = "emu-dev-development"
            self.env[
                "SCCACHE_GCS_OAUTH_URL"
            ] = "http://metadata.google.internal/computeMetadata/v1/instance/service-accounts/default/token"
            self.env["SCCACHE_GCS_RW_MODE"] = "READ_WRITE"
        else:
            self.env["SCCACHE_REDIS"] = ServerConfig.TARGET_MAP[self.target]
            logging.info("Using %s for sccache", ServerConfig.TARGET_MAP[self.target])
        # Never run ccache outside of presubmit, even if it might be available.
        if self.sccache:
            run([self.sccache, "-s"], self.env, "inf")

        return self

    def __exit__(self, exc_type, exc_value, tb):
        # We clear the cache in case of failures.
        if self.sccache:
            run([self.sccache, "-s"], self.env, "inf")
