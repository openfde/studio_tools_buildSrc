#!/usr/bin/env python3
#
# Copyright 2023 - The Android Open Source Project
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
import build_environment
import bazel
from pathlib import Path
import logging


class Symuploader:
    def __init__(self, env: build_environment.BuildEnvironment, bzl: bazel.BazelCmd):
        self.env = env
        self.bzl = bzl

    def upload_artifact(self, symbol_or_pdb: Path):
        if self.env.is_windows():
            params = [
                "-p",
                str(symbol_or_pdb),
                self.env.crashpad_server,
                self.env.crashpad_symbol_server_key,
            ]
        else:
            params = [
                "-p",
                "sym-upload-v2",
                "-k",
                self.env.crashpad_symbol_server_key,
                str(symbol_or_pdb),
                self.env.crashpad_server,
            ]
        try:
            self.bzl.run(
                target="@com_google_breakpad//:sym_upload",
                params=params,
            )
        except build_environment.CommandFailedException as cfe:
            if cfe.exit_code == 2:
                logging.info("Symbols already present in the server.")
            else:
                raise cfe

    def upload_artifacts(self, artifacts: [str]):
        for symbol_or_exe in self.bzl.query_artifacts(artifacts):
            self.upload_artifact(symbol_or_exe)
