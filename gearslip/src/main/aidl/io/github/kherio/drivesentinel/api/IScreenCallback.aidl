// IScreenCallback.aidl
package io.github.kherio.drivesentinel.api;

interface IScreenCallback {
    void onScreen(String screenJson);
    void onError(String message);
}
