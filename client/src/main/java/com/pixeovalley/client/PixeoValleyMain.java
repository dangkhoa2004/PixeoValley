package com.pixeovalley.client;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Graphics;
import java.awt.AWTException;
import java.awt.Robot;
import java.awt.event.KeyEvent;
import com.pixeovalley.client.app.PixeoValley;

public final class PixeoValleyMain {

    private PixeoValleyMain() {
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("PixeoValley");
        config.setWindowIcon("assets/logo.png");
        config.setWindowedMode(1280, 720);
        config.useVsync(true);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new PixeoValley() {
            @Override
            public void create() {
                super.create();
                // Khi mở từ một chương trình khác (IDE, terminal), Windows chặn việc đưa cửa sổ mới lên trước.
                // Nhấn và thả Alt trước sẽ mở khóa việc này (cùng cách người dùng hay làm), rồi mới yêu cầu focus.
                unlockForeground();
                ((Lwjgl3Graphics) Gdx.graphics).getWindow().focusWindow();
            }
        }, config);
    }

    private static void unlockForeground() {
        try {
            Robot robot = new Robot();
            robot.keyPress(KeyEvent.VK_ALT);
            robot.keyRelease(KeyEvent.VK_ALT);
        } catch (AWTException | SecurityException e) {
            // Không mở khóa được thì cửa sổ vẫn chạy bình thường, chỉ không tự lấy focus.
        }
    }
}
