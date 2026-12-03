
import platform
from undetected_chromedriver import Patcher

class ARMPatcher(Patcher):
    def _set_platform_name(self):
        """
        Set the platform and exe name based on the platform undetected_chromedriver is running on
        in order to download the correct chromedriver.
        """

        if self.platform.endswith("win32"):
            self.platform_name = "win32"
            self.exe_name %= ".exe"
        if self.platform.endswith(("linux", "linux2")):
            self.platform_name = self._get_linux_binary_name()
            self.exe_name %= ""
        if self.platform.endswith("darwin"):
            self.platform_name = self._get_mac_binary_name()
            self.exe_name %= ""

    def _get_linux_binary_name(self) -> str:
        if self.is_x64():
            return "linux64"
        else:
            return "linux-arm64"

    def _get_mac_binary_name(self) -> str:
        if self.is_old_chromedriver:
            return "mac64"
        else:
            if platform.machine() == "x86_64":
                return "mac-x64"
            else:
                return "mac-arm64"
            
    def is_x64(self):
        return platform.machine() == "x86_64"