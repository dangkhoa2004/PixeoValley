package com.pixeovalley.core.sim;

/** Kiểm tra một điểm (pixel bản đồ) có nằm trên mặt đất trên cạn hay không. */
@FunctionalInterface
public interface LandCheck {
    boolean isLand(float x, float y);
}
