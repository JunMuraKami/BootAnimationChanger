"""APK をビルドして署名し、Magisk モジュールの zip を作る。使い方: python build/build.py"""
import os,subprocess as S,shutil,zipfile,glob
R=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SDK=os.path.expandvars(r'%LOCALAPPDATA%\Android\Sdk');BT=SDK+r'\build-tools\31.0.0';AJ=SDK+r'\platforms\android-31\android.jar'
J=r'C:\Program Files\Android\Android Studio\jre\bin'
O=R+r'\build\out';shutil.rmtree(O,ignore_errors=True);os.makedirs(O+r'\cls')
def run(*a):S.run(a,check=True,cwd=R)
run(BT+r'\aapt2.exe','compile','--dir','app/res','-o',O+r'\res.zip')
run(BT+r'\aapt2.exe','link','-o',O+r'\base.apk','-I',AJ,'--manifest','app/AndroidManifest.xml','--java',O+r'\gen','-0','zip','-0','jpg',O+r'\res.zip')
src=glob.glob(R+r'\app\src\**\*.java',recursive=True)+glob.glob(O+r'\gen\**\*.java',recursive=True)
run(J+r'\javac.exe','-encoding','UTF-8','-source','8','-target','8','-Xlint:-options','-bootclasspath',AJ,'-classpath',BT+r'\core-lambda-stubs.jar','-d',O+r'\cls',*src)
run(J+r'\java.exe','-cp',BT+r'\lib\d8.jar','com.android.tools.r8.D8','--release','--min-api','29','--lib',AJ,'--output',O,*glob.glob(O+r'\cls\**\*.class',recursive=True))
with zipfile.ZipFile(O+r'\base.apk','a',zipfile.ZIP_DEFLATED) as z:z.write(O+r'\classes.dex','classes.dex')
run(BT+r'\zipalign.exe','-f','4',O+r'\base.apk',O+r'\al.apk')
# 署名鍵。なくすと、アプリを入れ直さないと更新できなくなる
# パスワードは build/key.pass に1行で書く。鍵と key.pass は公開しない (.gitignore)
K=R+r'\build\changer.jks'
PW=open(R+r'\build\key.pass').read().strip()
if not os.path.exists(K):run(J+r'\keytool.exe','-genkeypair','-keystore',K,'-storepass',PW,'-keypass',PW,'-alias','k','-keyalg','RSA','-keysize','2048','-validity','20000','-dname','CN=org.bootanimationchanger')
run(J+r'\java.exe','-jar',BT+r'\lib\apksigner.jar','sign','--ks',K,'--ks-pass','pass:'+PW,'--out',O+r'\changer.apk',O+r'\al.apk')
run(J+r'\java.exe','-jar',BT+r'\lib\apksigner.jar','verify','--min-sdk-version','29',O+r'\changer.apk')
Z=R+r'\BootAnimationChanger_v1.10.zip'
with zipfile.ZipFile(Z,'w',zipfile.ZIP_DEFLATED) as z:
    for d,_,fs in os.walk(R+r'\module'):
        for f in fs:
            p=os.path.join(d,f);b=open(p,'rb').read();assert b'\r' not in b,p
            z.writestr(os.path.relpath(p,R+r'\module').replace('\\','/'),b)
    z.write(O+r'\changer.apk','system/app/BootAnimationChanger/BootAnimationChanger.apk',zipfile.ZIP_STORED)
print(Z,os.path.getsize(Z))
