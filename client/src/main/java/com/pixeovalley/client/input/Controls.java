package com.pixeovalley.client.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.badlogic.gdx.controllers.Controllers;
import com.pixeovalley.client.config.Action;
import com.pixeovalley.client.config.KeyBindings;
import com.pixeovalley.client.ui.Painter;

/**
 * Điểm nhập input chung cho bàn phím, chuột và gamepad. Mỗi khung hình, màn hình gọi {@link #poll()}
 * rồi đọc các cờ: cờ cạnh (vừa bấm) cho menu và hành động, còn {@link #moveX} và {@link #moveY} là
 * hướng đang giữ cho việc di chuyển.
 *
 * <p>Phím bàn phím lấy từ {@link KeyBindings} nên người chơi đổi được. Phím mũi tên luôn dùng được để điều hướng.
 *
 * <p>Gamepad (chuẩn Xbox, nếu có tay cầm được kết nối):
 * <ul>
 *   <li>Cần trái hoặc D-pad: di chuyển và điều hướng menu.</li>
 *   <li>A: xác nhận / chọn. B: quay lại / đóng. Start: tạm dừng.</li>
 *   <li>X: mở cái đe. Y: bản đồ nhỏ. LB, RB, D-pad xuống: bình thuốc 1, 2, 3.</li>
 * </ul>
 */
public final class Controls {

    /** Hành động của 6 ô kỹ năng, theo thứ tự ô. */
    private static final Action[] SKILL_ACTIONS = {Action.SKILL_1, Action.SKILL_2, Action.SKILL_3, Action.SKILL_4,
            Action.SKILL_5, Action.SKILL_6};

    private static final float STICK_DEAD_ZONE = 0.25f;

    private final KeyBindings keys;
    private final GamepadPoller gamepad = new GamepadPoller();

    /** Hướng di chuyển đang giữ, trong [-1, 1]. Cộng cả phím và cần analog. */
    public float moveX;
    public float moveY;

    /** Cờ cạnh: đúng trong đúng khung hình có sự kiện. */
    public boolean up;
    public boolean down;
    public boolean left;
    public boolean right;
    public boolean confirm;
    /** Phím xác nhận đang được giữ (không chỉ vừa nhấn). Dùng cho nút giữ-để-xác-nhận. */
    public boolean confirmHeld;
    public boolean cancel;
    public boolean pause;
    public boolean forge;
    public boolean map;
    /** Phím mở chat vừa nhấn (đổi được trong Cài đặt). */
    public boolean chat;
    /** Phím Enter (cả Enter số) vừa nhấn. Khác {@link #confirm}: Space không gửi chat. */
    public boolean enter;
    /** Phím kỹ năng 1-6 vừa nhấn trong khung này, theo thứ tự ô. */
    public final boolean[] skill = new boolean[SKILL_ACTIONS.length];
    /** Phím uống bình máu vừa nhấn. */
    public boolean potion;
    /** Phím Tab vừa nhấn: đổi tab lọc trong Túi đồ. Cố định, không đi theo phím gán. */
    public boolean tab;
    /** Phím E vừa nhấn: mặc hoặc dùng vật phẩm trong Túi đồ. Cố định, không đi theo phím gán. */
    public boolean equip;
    /** Phím Backspace vừa nhấn: tháo trang bị cùng ô với món đang chọn trong Túi đồ. */
    public boolean unequip;

    /** Số nấc cuộn chuột kể từ lần poll trước (dương là cuộn lên). */
    public int wheelSteps;
    /** Chuột trái vừa được bấm trong khung hình này. */
    public boolean click;
    /** Mã phím vừa được nhấn trong khung hình này (dùng khi gán phím), hoặc -1. */
    public int typedKey = -1;
    /** Ký tự in được vừa gõ trong khung hình này (dùng để nhập tên), hoặc 0. */
    public char typedChar;
    private int pendingWheel;
    private int pendingKey = -1;
    private char pendingChar;

    public Controls(KeyBindings keys) {
        this.keys = keys;
    }

    /** Đăng ký nhận sự kiện cuộn chuột. Gọi một lần khi khởi động. */
    public void install() {
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean scrolled(float amountX, float amountY) {
                pendingWheel += amountY > 0 ? 1 : (amountY < 0 ? -1 : 0);
                return true;
            }

            @Override
            public boolean keyDown(int keycode) {
                pendingKey = keycode;
                return false;
            }

            @Override
            public boolean keyTyped(char character) {
                // Chỉ giữ ký tự in được; Enter, Backspace và ký tự điều khiển được xử lý bằng keyDown.
                if (character >= 32 && character != 127) {
                    pendingChar = character;
                }
                return false;
            }
        });
    }

    /** Đọc input của khung hình hiện tại. */
    public void poll() {
        moveX = 0;
        moveY = 0;
        up = pressed(Action.MOVE_UP, Input.Keys.UP);
        down = pressed(Action.MOVE_DOWN, Input.Keys.DOWN);
        left = pressed(Action.MOVE_LEFT, Input.Keys.LEFT);
        right = pressed(Action.MOVE_RIGHT, Input.Keys.RIGHT);
        confirm = keyJust(Action.CONFIRM, Input.Keys.ENTER) || keyJust(Action.CONFIRM, Input.Keys.SPACE);
        confirmHeld = heldKey(Action.CONFIRM, Input.Keys.ENTER) || heldKey(Action.CONFIRM, Input.Keys.SPACE);
        pause = keyJust(Action.PAUSE, Input.Keys.ESCAPE);
        cancel = pause;
        forge = keyJust(Action.FORGE, -1);
        map = keyJust(Action.MAP, -1);
        chat = keyJust(Action.CHAT, -1);
        enter = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.NUMPAD_ENTER);
        for (int i = 0; i < SKILL_ACTIONS.length; i++) {
            skill[i] = keyJust(SKILL_ACTIONS[i], -1);
        }
        potion = keyJust(Action.POTION, -1);
        tab = Gdx.input.isKeyJustPressed(Input.Keys.TAB);
        equip = Gdx.input.isKeyJustPressed(Input.Keys.E);
        unequip = Gdx.input.isKeyJustPressed(Input.Keys.BACKSPACE);

        if (heldKey(Action.MOVE_LEFT, Input.Keys.LEFT)) {
            moveX -= 1;
        }
        if (heldKey(Action.MOVE_RIGHT, Input.Keys.RIGHT)) {
            moveX += 1;
        }
        if (heldKey(Action.MOVE_DOWN, Input.Keys.DOWN)) {
            moveY -= 1;
        }
        if (heldKey(Action.MOVE_UP, Input.Keys.UP)) {
            moveY += 1;
        }

        gamepad.poll();
        if (gamepad.connected()) {
            up |= gamepad.justPressed(GamepadPoller.DPAD_UP);
            down |= gamepad.justPressed(GamepadPoller.DPAD_DOWN);
            left |= gamepad.justPressed(GamepadPoller.DPAD_LEFT);
            right |= gamepad.justPressed(GamepadPoller.DPAD_RIGHT);
            confirm |= gamepad.justPressed(GamepadPoller.A);
            cancel |= gamepad.justPressed(GamepadPoller.B);
            pause |= gamepad.justPressed(GamepadPoller.START);
            forge |= gamepad.justPressed(GamepadPoller.X);
            map |= gamepad.justPressed(GamepadPoller.Y);
            potion |= gamepad.justPressed(GamepadPoller.LB);
            skill[0] |= gamepad.justPressed(GamepadPoller.RB);
            moveX += gamepad.stickX();
            moveY += gamepad.stickY();
        }
        moveX = Math.max(-1, Math.min(1, moveX));
        moveY = Math.max(-1, Math.min(1, moveY));

        // Điều hướng menu theo cạnh của cần: đẩy quá ngưỡng một lần thì tính là một lần bấm.
        if (gamepad.connected()) {
            left |= gamepad.stickEdgeLeft();
            right |= gamepad.stickEdgeRight();
            up |= gamepad.stickEdgeUp();
            down |= gamepad.stickEdgeDown();
        }

        wheelSteps = pendingWheel;
        pendingWheel = 0;
        typedKey = pendingKey;
        pendingKey = -1;
        typedChar = pendingChar;
        pendingChar = 0;
        click = Gdx.input.justTouched() && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
    }

    /** Vị trí chuột theo gốc dưới-trái của màn hình, khớp với hệ tọa độ của Painter và HUD. */
    public static float mouseX() {
        return Gdx.input.getX();
    }

    public static float mouseY(float screenHeight) {
        return screenHeight - Gdx.input.getY();
    }

    /** Cờ "vừa bấm" của một hành động, kèm một phím dự phòng (-1 nếu không có). */
    private boolean keyJust(Action action, int fallback) {
        if (Gdx.input.isKeyJustPressed(keys.keyFor(action))) {
            return true;
        }
        return fallback >= 0 && Gdx.input.isKeyJustPressed(fallback);
    }

    private boolean pressed(Action action, int fallback) {
        return keyJust(action, fallback);
    }

    private boolean heldKey(Action action, int fallback) {
        return Gdx.input.isKeyPressed(keys.keyFor(action)) || Gdx.input.isKeyPressed(fallback);
    }

    /** Có tay cầm đang kết nối hay không. */
    boolean gamepadConnected() {
        return gamepad.connected();
    }

    /** Trạng thái gamepad: đọc nút theo ánh xạ của tay cầm, bỏ qua nếu không có tay cầm hoặc lỗi đọc. */
    private static final class GamepadPoller {

        static final int A = 0;
        static final int B = 1;
        static final int X = 2;
        static final int Y = 3;
        static final int LB = 4;
        static final int RB = 5;
        static final int START = 6;
        static final int DPAD_UP = 7;
        static final int DPAD_DOWN = 8;
        static final int DPAD_LEFT = 9;
        static final int DPAD_RIGHT = 10;

        private static final int BUTTON_COUNT = 11;
        /** Số khung hình chờ giữa hai lần tìm tay cầm khi chưa có tay cầm nào. */
        private static final int SEARCH_INTERVAL_FRAMES = 60;
        private static final String LOG_TAG = "Controls";

        private Controller pad;
        private int framesUntilSearch;
        private boolean reportedSearchError;
        private final boolean[] previous = new boolean[BUTTON_COUNT];
        private final boolean[] current = new boolean[BUTTON_COUNT];
        private boolean leftWasTilted;
        private boolean rightWasTilted;
        private boolean upWasTilted;
        private boolean downWasTilted;
        private float x;
        private float y;
        private boolean edgeLeft;
        private boolean edgeRight;
        private boolean edgeUp;
        private boolean edgeDown;

        boolean connected() {
            return pad != null;
        }

        void poll() {
            if (pad != null && !isStillConnected()) {
                pad = null;
            }
            if (pad == null) {
                if (framesUntilSearch-- <= 0) {
                    findPad();
                    framesUntilSearch = SEARCH_INTERVAL_FRAMES;
                }
                if (pad == null) {
                    return;
                }
            }
            try {
                ControllerMapping m = pad.getMapping();
                System.arraycopy(current, 0, previous, 0, BUTTON_COUNT);
                current[A] = pad.getButton(m.buttonA);
                current[B] = pad.getButton(m.buttonB);
                current[X] = pad.getButton(m.buttonX);
                current[Y] = pad.getButton(m.buttonY);
                current[LB] = pad.getButton(m.buttonL1);
                current[RB] = pad.getButton(m.buttonR1);
                current[START] = pad.getButton(m.buttonStart);
                current[DPAD_UP] = pad.getButton(m.buttonDpadUp);
                current[DPAD_DOWN] = pad.getButton(m.buttonDpadDown);
                current[DPAD_LEFT] = pad.getButton(m.buttonDpadLeft);
                current[DPAD_RIGHT] = pad.getButton(m.buttonDpadRight);

                x = applyDeadZone(pad.getAxis(m.axisLeftX));
                // Trục Y của cần: đẩy lên cho giá trị âm, nên đảo dấu để lên là dương.
                y = -applyDeadZone(pad.getAxis(m.axisLeftY));

                edgeLeft = tiltEdge(x < -0.5f, leftWasTilted);
                leftWasTilted = x < -0.5f;
                edgeRight = tiltEdge(x > 0.5f, rightWasTilted);
                rightWasTilted = x > 0.5f;
                edgeUp = tiltEdge(y > 0.5f, upWasTilted);
                upWasTilted = y > 0.5f;
                edgeDown = tiltEdge(y < -0.5f, downWasTilted);
                downWasTilted = y < -0.5f;
            } catch (RuntimeException e) {
                // Tay cầm rút ra giữa chừng hoặc ánh xạ lạ: bỏ kết nối, sẽ tìm lại sau.
                Gdx.app.error(LOG_TAG, "Đọc gamepad lỗi, bỏ kết nối tay cầm: " + e.getMessage(), e);
                pad = null;
            }
        }

        private void findPad() {
            pad = null;
            try {
                if (Controllers.getControllers().size > 0) {
                    pad = Controllers.getControllers().first();
                }
            } catch (RuntimeException e) {
                // Hệ điều khiển không dùng được: chơi bằng bàn phím và chuột như bình thường.
                // Lỗi này lặp lại mỗi lần tìm, nên chỉ ghi một lần.
                if (!reportedSearchError) {
                    reportedSearchError = true;
                    Gdx.app.error(LOG_TAG, "Không dò được gamepad, tiếp tục với bàn phím và chuột: " + e.getMessage(), e);
                }
                pad = null;
            }
        }

        private boolean isStillConnected() {
            try {
                return Controllers.getControllers().contains(pad, true);
            } catch (RuntimeException e) {
                Gdx.app.error(LOG_TAG, "Không kiểm tra được trạng thái gamepad, coi như đã ngắt: " + e.getMessage(), e);
                return false;
            }
        }

        boolean justPressed(int button) {
            return pad != null && current[button] && !previous[button];
        }

        float stickX() {
            return x;
        }

        float stickY() {
            return y;
        }

        boolean stickEdgeLeft() {
            return edgeLeft;
        }

        boolean stickEdgeRight() {
            return edgeRight;
        }

        boolean stickEdgeUp() {
            return edgeUp;
        }

        boolean stickEdgeDown() {
            return edgeDown;
        }

        private static boolean tiltEdge(boolean nowTilted, boolean wasTilted) {
            return nowTilted && !wasTilted;
        }

        private static float applyDeadZone(float value) {
            return Math.abs(value) < STICK_DEAD_ZONE ? 0 : value;
        }
    }
}
