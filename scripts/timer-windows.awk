# Run on Android. Only return visible timer-sized candidates and our overlay.
# Never print raw window records, titles, text, or unrelated packages.
function report() {
    if (!overlay || !visible || !mainDisplay || !frame) return
    if (owner == app) {
        print "Reels Timer", x, y, right, bottom
        ours++
        return
    }
    if (w <= 0 || h <= 0 || x < .65*w || right < .90*w || y < 0 ||
        y > .20*h || bottom > .25*h || right-x < .13*w ||
        bottom-y < .02*h || bottom-y > .09*h) return
    if (owner ~ /^[A-Za-z][A-Za-z_0-9]*(\.[A-Za-z0-9_]+)+$/) {
        print "Upper-right candidate", owner, x, y, right, bottom
        candidates++
    }
}
BEGIN { if (!app) app = "dev.scrolltimer" }
/^[[:space:]]*Window #[0-9]+/ {
    report()
    owner = ""
    mainDisplay = overlay = visible = frame = w = h = 0
}
$1 == "mDisplayId=0" { mainDisplay = 1 }
/mOwnerUid=/ {
    for (i=1; i<=NF; i++) if ($i ~ /^package=/) owner = substr($i,9)
}
/ty=(ACCESSIBILITY_OVERLAY|APPLICATION_OVERLAY)( |$)/ { overlay = 1 }
/Frames: .* frame=\[/ {
    for (i=1; i<=NF; i++) {
        # Android may offset the display rectangle below the status bar.
        if ($i ~ /^display=\[/) {
            split($i, d, /[^0-9-]+/)
            w = d[4]+0; h = d[5]+0
        }
        if ($i ~ /^frame=\[/) {
            split($i, f, /[^0-9-]+/)
            x = f[2]+0; y = f[3]+0; right = f[4]+0; bottom = f[5]+0
            frame = 1
        }
    }
}
$1 == "isVisible=true" { visible = 1 }
END {
    report()
    print "Visible Reels Timer windows", ours+0, "upper-right candidates", candidates+0
}
