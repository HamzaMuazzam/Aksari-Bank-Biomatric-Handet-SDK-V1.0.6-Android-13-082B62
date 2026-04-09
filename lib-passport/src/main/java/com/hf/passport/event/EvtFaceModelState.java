package com.hf.passport.event;

/**
 * Face模型状态
 * <p>
 * Author: rocks
 * Date: 2024/11/6
 */
public class EvtFaceModelState {

    private boolean isReady;

    public EvtFaceModelState(boolean isReady) {
        this.isReady = isReady;
    }

    public boolean isReady() {
        return isReady;
    }

    public void setReady(boolean ready) {
        isReady = ready;
    }
}
