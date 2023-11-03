#!/usr/bin/env python3
#
# Copyright 2018 - The Android Open Source Project
#
# Licensed under the Apache License, Version 2.0 (the',  help="License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an',  help="AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
import argparse
import logging
import multiprocessing
import os
import platform
import sys
from pathlib import Path

from log_handler import config_logging
from server_config import ServerConfig
from utils import AOSP_ROOT, BAZEL, is_presubmit, log_system_info, run


def main(argv):
    config_logging()
    log_system_info()

    parser = argparse.ArgumentParser(description="Builds the android emulator")
    parser.add_argument("--out", type=str, required=True, help="The output directory")
    parser.add_argument(
        "--dist", type=str, required=True, help="The destination directory"
    )
    parser.add_argument(
        "--build-id",
        type=str,
        default=[],
        required=True,
        dest="build_id",
        help="The emulator build number",
    )
    parser.add_argument(
        "--target",
        type=str,
        default=platform.system(),
        help="The build target, defaults to current os",
    )

    args = parser.parse_args()
    os.environ["GIT_DISCOVERY_ACROSS_FILESYSTEM"] = "1"
    target = platform.system().lower()

    if args.target:
        target = args.target.lower()

    out = Path(args.out)
    if not out.is_absolute():
        out = AOSP_ROOT / args.out

    with ServerConfig(is_presubmit(args.build_id), args) as cfg:
        run([BAZEL, "build", "@zlib//:all"], cfg.get_env())

    logging.info("Build completed!")


if __name__ == "__main__":
    main(sys.argv)

    try:
        main(sys.argv)
        sys.exit(0)
    except (Exception, KeyboardInterrupt) as exc:
        sys.exit(exc)
