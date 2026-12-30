package com.hamza.lumo.home;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

/** What happens when the smart search row is tapped. */
public final class SmartSearchActions {
    private SmartSearchActions() {}

    public static Intent intentFor(Context context, SmartSearch.Result r) {
        switch (r.kind) {
            case TIMER:
                return new Intent(android.provider.AlarmClock.ACTION_SET_TIMER)
                        .putExtra(android.provider.AlarmClock.EXTRA_LENGTH, Integer.parseInt(r.value));
            case SETTING:
                return new Intent(r.value);
            case LINK:
                return new Intent(Intent.ACTION_VIEW, Uri.parse(r.value));
            case EMAIL:
                return new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + r.value));
            case PHONE:
                return new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(r.value)));
            default:
                return new Intent(context, CopyActivity.class).putExtra(CopyActivity.EXTRA_TEXT, r.value);
        }
    }
}
