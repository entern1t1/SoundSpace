from pathlib import Path
root=Path(__file__).resolve().parents[1]/"app/src/main/java/com/xz1/soundspace"
up=(root/"ReleaseUpdater.java").read_text(encoding="utf8")
main=(root/"MainActivity.java").read_text(encoding="utf8")
checks={
    "fixed official TLS public API":'"https://api.github.com/repos/entern1t1/"' in up and 'setInstanceFollowRedirects(false)' in up,
    "strict release and asset URLs":'page.equals(r.optString("html_url"))' in up and 'url.equals(root+"download/"+tag+"/"+name)' in up,
    "bounded response/timeouts":'LIMIT=256*1024' in up and 'setConnectTimeout(5000)' in up and 'setReadTimeout(6000)' in up,
    "async no startup blocking":'new Thread(' in up and '.runOnUiThread(' in up and 'ReleaseUpdater.schedule(this,' in main,
    "manual settings":'ReleaseUpdater.check(this,' in main,
    "throttled 12 h":'PERIOD=12L*60*60*1000' in up,
    "current version from installed package":'getPackageInfo(a.getPackageName(),0).versionName' in up,
    "stable versions only":'optBoolean("draft",true)' in up and 'optBoolean("prerelease",true)' in up and 'compare(tag,current)<=0' in up,
    "dismissed version local only":'putString("dismissed",found.version)' in up,
    "only ordinary browser ACTION_VIEW":'Intent.ACTION_VIEW' in up and 'REQUEST_INSTALL_PACKAGES' not in up and 'PackageInstaller' not in up,
    "manual errors suppressed when automatic":'if(!success){if(manual)' in up,
    "only visible when busy guard permits":'a.hasWindowFocus()' in up and '(!manual && a instanceof MainActivity' in up,
    "does not use accounts or cleaning/media data":all(w not in up for w in ['CredentialsStore','DavClient','LibraryStore','TrashStore','CleanerCore']),
}
assert all(checks.values()), [k for k,v in checks.items() if not v]
print(len(checks), "release updater safety source guards passed")