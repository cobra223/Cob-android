# Execute par GitHub apres "npx cap add android" : installe le plugin COB et les permissions.
import shutil, pathlib
base = pathlib.Path('android/app/src/main')
java = base / 'java/com/cobra/cob'
java.mkdir(parents=True, exist_ok=True)
for f in ('MainActivity.java', 'CobLauncher.java'):
    shutil.copy(f, java / f)

mf = base / 'AndroidManifest.xml'
x = mf.read_text(encoding='utf-8')
add = '''    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />
    <queries>
        <intent>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent>
        <intent>
            <action android:name="android.speech.RecognitionService" />
        </intent>
        <intent>
            <action android:name="android.intent.action.TTS_SERVICE" />
        </intent>
    </queries>
'''
assert '<application' in x
if 'android.speech.RecognitionService' not in x:
    x = x.replace('<application', add + '    <application', 1)
mf.write_text(x, encoding='utf-8')
print('patch OK')
