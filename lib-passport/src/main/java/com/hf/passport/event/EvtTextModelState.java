package com.hf.passport.event;

/**
 * Text模型状态
 * <p>
 * Author: rocks
 * Date: 2024/11/6
 */
public class EvtTextModelState {

    private boolean isReady;

    public EvtTextModelState(boolean isReady) {
        this.isReady = isReady;
    }

    public boolean isReady() {
        return isReady;
    }

    public void setReady(boolean ready) {
        isReady = ready;
    }
}
