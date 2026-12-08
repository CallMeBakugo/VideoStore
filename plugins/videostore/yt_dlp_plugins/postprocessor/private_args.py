"""Keep remote URLs out of helper process arguments during a download."""

import os
import sys

from yt_dlp.postprocessor.common import PostProcessor


def _check_process_args(event, args):
    if event in ("subprocess.Popen", "os.exec", "os.posix_spawn"):
        command = args[1]
    elif event == "os.system":
        command = args[0]
    else:
        return

    if isinstance(command, (str, bytes)):
        command = [command]
    if any("://" in os.fsdecode(arg) for arg in command):
        raise PermissionError("VideoStore blocked a remote URL in helper arguments")


class VideoStorePrivateArgsPP(PostProcessor):
    def __init__(self, downloader):
        super().__init__(downloader)
        # Installed at yt-dlp startup, before extraction or downloader selection.
        sys.addaudithook(_check_process_args)
