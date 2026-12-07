# -*- coding: utf-8 -*-
import sys, zipfile, os

def main():
    if len(sys.argv) != 4:
        print("usage: add_dex.py unsigned.apk classes.dex output.apk")
        return 2
    src, dex, dst = sys.argv[1], sys.argv[2], sys.argv[3]
    with zipfile.ZipFile(src, "r") as zin, zipfile.ZipFile(dst, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            if item.filename == "classes.dex":
                continue
            data = zin.read(item.filename)
            zout.writestr(item, data)
        zout.write(dex, "classes.dex")
    print("added", dex, "->", dst, os.path.getsize(dst), "bytes")
    return 0

if __name__ == "__main__":
    sys.exit(main())