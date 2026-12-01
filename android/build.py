"""Build and sign the standalone APK using SDK tools and the NDK."""
import argparse
import os
from pathlib import Path
import platform
import secrets
import subprocess
import tempfile
import zipfile

here = Path(__file__).resolve().parent
root = here.parent
parser = argparse.ArgumentParser()
parser.add_argument("--init-key", action="store_true")
args = parser.parse_args()
sdk = Path(os.environ["ANDROID_HOME"])
ndk = Path(os.environ["ANDROID_NDK_HOME"])
bt = Path(os.environ.get("ANDROID_BUILD_TOOLS", sdk / "build-tools/34.0.0"))
android = Path(os.environ.get("ANDROID_JAR", sdk / "platforms/android-34/android.jar"))
keydir = Path(os.environ.get("MOCHIPOD_SIGNING_DIR", Path.home()/".android/mochipod-signing"))
store = keydir / "mochipod.p12"
password = keydir / "password"
windows = os.name == "nt"
exe = ".exe" if windows else ""
def run(*command):
    subprocess.run(list(map(str, command)), check=True)

if args.init_key:
    keydir.mkdir(parents=True, exist_ok=True, mode=0o700)
    if store.exists() or password.exists():
        parser.error("Signing material already exists")
    with password.open("x", encoding="ascii") as f:
        password.chmod(0o600)
        f.write(secrets.token_urlsafe(48))
    run("keytool","-genkeypair","-storetype","PKCS12","-keystore",store,
        "-storepass:file",password,"-alias","mochipod","-keyalg","RSA","-keysize","3072",
        "-validity","10000","-dname","CN=MochiPod Android")
if not store.is_file() or not password.is_file():
    parser.error("Restore the signing directory, or use --init-key for the first build")

host = {"Windows":"windows","Darwin":"darwin","Linux":"linux"}[platform.system()]
clang = ndk / f"toolchains/llvm/prebuilt/{host}-x86_64/bin/clang{exe}"
out = root / "build/android"
out.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory(dir=out) as tmp:
    work = Path(tmp)
    apk = work/"base.apk"
    resources = work/"resources.zip"
    run(bt/("aapt2"+exe),"compile","--dir",here/"res","-o",resources)
    run(bt/("aapt2"+exe),"link",resources,"-I",android,"--manifest",here/"AndroidManifest.xml","-o",apk)
    classes = work/"classes"
    classes.mkdir()
    run("javac","--release","8","-encoding","UTF-8","-classpath",android,"-d",classes,
        *sorted((here/"java").glob("*.java")))
    run("jar","cf",work/"app.jar","-C",classes,".")
    run("java","-cp",os.getenv("D8_JAR",bt/"lib/d8.jar"),"com.android.tools.r8.D8","--lib",android,"--min-api","24",
        "--output",work,work/"app.jar")
    sources = [here/"native/adapter.c", *sorted((root/"src/core").glob("*.c")),
               root/"src/input/wheel.c", root/"src/storage/save.c"]
    targets = {"arm64-v8a":"aarch64","armeabi-v7a":"armv7a","x86_64":"x86_64","x86":"i686"}
    with zipfile.ZipFile(apk,"a",zipfile.ZIP_DEFLATED) as archive:
        archive.write(work/"classes.dex","classes.dex")
        archive.write(here/"NOTICES.txt","assets/NOTICES.txt")
        for abi,target in targets.items():
            lib = work/"libmochipod.so"
            run(clang,f"--target={target}-linux-android"+("eabi" if target=="armv7a" else "")+"24",
                "-std=c11","-O2","-shared","-fPIC","-fvisibility=hidden","-Wl,-z,max-page-size=16384",
                "-Wl,--no-undefined","-Wl,-s","-I",here/"native",*sources,"-o",lib)
            archive.write(lib,f"lib/{abi}/{lib.name}")
    run(bt/("zipalign"+exe),"-f","4",apk,work/"aligned.apk")
    result = out/"MochiPod.apk"
    signer = ["java","-jar",bt/"lib/apksigner.jar"]
    run(*signer,"sign","--ks",store,"--ks-pass",f"file:{password}","--v4-signing-enabled","false",
        "--out",work/"signed.apk",work/"aligned.apk")
    run(*signer,"verify","--verbose","--print-certs",work/"signed.apk")
    (work/"signed.apk").replace(result)
    print(result)
