package com.pixeovalley.client.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import com.pixeovalley.core.data.GameData;
import com.pixeovalley.core.sim.PlayerProfile;
import com.pixeovalley.client.app.AppContext;

/** Chọn màn hình mở đầu khi khởi động game. */
public final class LaunchScreens {

    private LaunchScreens() {
    }

    /**
     * Người chơi đã có hồ sơ thì tải thế giới rồi vào thẳng thế giới chính, đúng vị trí đã lưu. Người chơi mới
     * (hoặc hồ sơ hỏng, nhân vật không còn tồn tại) thì qua màn hình tạo nhân vật.
     */
    public static Screen first(Game game, AppContext ctx) {
        PlayerProfile profile = ctx.profile;
        if (profile != null) {
            for (GameData.HeroDef hero : ctx.data.heroes()) {
                if (hero.id().equals(profile.heroId())) {
                    return new LoadingScreen(game, ctx,
                            () -> new OverworldScreen(game, ctx, hero, profile.heroX(), profile.heroY()));
                }
            }
        }
        return new NewGameScreen(game, ctx);
    }
}
