/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.server.wm;

import android.content.Context;
import android.os.Handler;
import android.view.Surface;

import java.util.function.Consumer;

/**
 * Reports proposed panel rotation changes to AudioService.
 *
 * This mirrors the stock ZUI AudioService.AudioOrientationEventListener:
 * the proposed rotation (WindowOrientationListener, i.e. the sensor-based
 * device orientation before the display rotation settles) is forwarded to
 * the audio HAL as the "gsensor_rotation" parameter, which drives the
 * four-speaker CS35L41 CH_BAL mapping.  It is deliberately separate from
 * the display "rotation" parameter sent by
 * {@code com.android.server.audio.RotationHelper}: proposed rotation and
 * display rotation are different signals and map to different values.
 *
 * This class lives in the wm package because
 * {@link WindowOrientationListener#isRotationResolverEnabled()} is
 * package-private there; a subclass in another package could not
 * override it.
 *
 * Callbacks are delivered on the supplied handler thread.
 */
public class AudioOrientationEventListener extends WindowOrientationListener {

    private final Consumer<Integer> mRotationCallback;
    private int mCurrentRotation;

    public AudioOrientationEventListener(Context context, Handler handler,
            @Surface.Rotation int defaultRotation, Consumer<Integer> rotationCallback) {
        super(context, handler, defaultRotation);
        mRotationCallback = rotationCallback;
        mCurrentRotation = getProposedRotation();
    }

    @Override
    public void onProposedRotationChanged(int rotation) {
        final int proposedRotation = getProposedRotation();
        if (proposedRotation != mCurrentRotation) {
            mCurrentRotation = proposedRotation;
            mRotationCallback.accept(proposedRotation);
        }
    }

    @Override
    boolean isRotationResolverEnabled() {
        // Proposed rotation is used as-is; do not consult RotationResolver.
        return false;
    }

    @Override
    public boolean isKeyguardShowingAndNotOccluded() {
        // Keep tracking panel orientation under the keyguard: the value
        // only steers speaker channel mapping in the HAL.
        return false;
    }
}
