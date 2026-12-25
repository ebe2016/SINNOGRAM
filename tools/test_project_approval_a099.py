#!/usr/bin/env python3
"""Run the actual Apps Script in a local fictional-sheet mock, without Google access."""
import pathlib
import subprocess
subprocess.run(["node", str(pathlib.Path(__file__).with_suffix(".js"))], check=True)
