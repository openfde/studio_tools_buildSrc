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
import json
import logging
import os
import platform
import socket
import subprocess
import sys
from pathlib import Path
from threading import currentThread

from log_handler import LogHandler
from time_formatter import TimeFormatter


class CommandFailedException(Exception):
    pass


current_file = Path(__file__).resolve()

AOSP_ROOT = current_file.parents[3]
BAZEL = (
    AOSP_ROOT / "prebuilts" / "bazel" / f"{platform.system().lower()}-x86_64" / "bazel"
)
TARGET_MAP = {
    "windows": "windows-x86_64",
    "linux": "linux-x86_64",
    "darwin": "darwin-x86_64",
}


def is_presubmit(build_id):
    return build_id.startswith("P")


def get_host_and_ip():
    """Try to get my hostname and ip address."""
    st = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        st.connect(("10.255.255.255", 1))
        my_ip = st.getsockname()[0]
    except Exception:
        my_ip = "127.0.0.1"
    finally:
        st.close()

    try:
        hostname = socket.gethostname()
    except Exception:
        hostname = "Unkwown"

    return hostname, my_ip


def log_system_info():
    """Log some useful system information."""
    version = f"{sys.version_info[0]}.{sys.version_info[1]}.{sys.version_info[2]}"
    hostname, my_ip = get_host_and_ip()

    logging.info(
        "Hello from %s (%s). I'm a %s build bot", hostname, my_ip, platform.system()
    )
    logging.info("My uname is: %s", platform.uname())


def run(cmd, env, cwd=AOSP_ROOT, throw_on_failure=True):
    cmd_env = os.environ.copy()
    cmd_env.update(env)
    is_windows = platform.system() == "Windows"

    cmd = [str(x) for x in cmd]
    logging.info("=" * 140)
    logging.info(json.dumps(cmd_env, sort_keys=True))
    logging.info("%s $> %s", cwd, " ".join(cmd))
    logging.info("=" * 140)

    proc = subprocess.Popen(
        cmd,
        encoding="utf-8",
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        shell=is_windows,  # Make sure windows propagates ENV vars properly.
        cwd=cwd,
        env=cmd_env,
    )

    log_handler = LogHandler()
    log_handler.start_log_proc(proc)

    proc.wait()
    if proc.returncode != 0 and throw_on_failure:
        raise CommandFailedException(f"{' '.join(cmd)} Status: {proc.returncode} != 0")
