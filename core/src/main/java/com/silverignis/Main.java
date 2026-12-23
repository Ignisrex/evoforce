package com.silverignis;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.crashinvaders.vfx.VfxManager;
import com.crashinvaders.vfx.effects.BloomEffect;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.silverignis.assets.GameAssets;
import com.silverignis.assets.GeneratedAssets;
import com.silverignis.audio.AudioService;
import com.silverignis.audio.AudioSettings;
import com.silverignis.audio.GameAudio;
import com.silverignis.environment.CaveTheme;
import com.silverignis.environment.GameEnvironment;
import com.silverignis.input.GamepadInputSource;
import com.silverignis.input.InputManager;
import com.silverignis.input.KeyboardInputSource;
import com.silverignis.particles.Anchor;
import com.silverignis.particles.Channel;
import com.silverignis.particles.EmitterSpec;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.particles.ParticleBatch;
import com.silverignis.particles.Vfx;
import com.silverignis.registry.MonsterRegistry;
import com.silverignis.render.RenderContext;
import com.silverignis.render.RenderTools;
import com.silverignis.render.SkillShaders;
import com.silverignis.render.CharacterBillboard;
import com.silverignis.render.WorldRenderer;
import com.silverignis.render.WorldSprites;
import com.silverignis.screens.MainMenuScreen;
import com.silverignis.sessions.GameSession;
import com.silverignis.settings.DisplaySettings;
import com.silverignis.skills.visuals.SkillVisuals;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends Game {
    public final RenderTools rendering;

    public Main() {
        this(new RenderTools() {});
    }

    public Main(RenderTools rendering) {
        this.rendering = rendering;
    }


    public SpriteBatch batch;
    public BitmapFont font;
    public FitViewport viewport;
    public DisplaySettings displaySettings;
    public final GameAssets assets = new GameAssets();
    public final AudioSettings audioSettings = new AudioSettings();
    public final AudioService audio = new GameAudio(assets, audioSettings);
    public final MonsterRegistry monsterRegistry = new MonsterRegistry(assets);
    public GeneratedAssets generated;
    public GameEnvironment environment;
    public WorldRenderer worldRenderer;
    public SkillShaders skillShaders;
    public CharacterBillboard.Resources characters;
    public RenderContext renderContext;
    public VfxManager vfxManager;
    public BloomEffect bloomEffect;

    public GameSession session;

    public final InputManager input = new InputManager();
    public final InputMultiplexer inputMux = new InputMultiplexer();

    public ParticleEngine particles;
    public ParticleBatch particleBatch;
    private WorldSprites worldSprites;

    public void create(){
        System.out.println("[Graphics] " + Gdx.graphics.getGLVersion().getDebugVersionString());
        batch = new SpriteBatch();
        font = new BitmapFont();
        viewport = new FitViewport(16, 9);
        displaySettings = new DisplaySettings(Gdx.graphics, rendering,
            Gdx.app.getPreferences(DisplaySettings.PREFERENCES));
        displaySettings.load();
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        loadAssets();
        audioSettings.load(Gdx.app.getPreferences(AudioSettings.PREFERENCES));
        Vfx.init(assets);

        this.generated = new GeneratedAssets();
        EmitterSpec.init(generated.pixel());

        this.worldRenderer = new WorldRenderer();
        this.environment = new GameEnvironment(viewport, CaveTheme.cave(assets.caveWall(), assets.caveFloor(), null),
            worldRenderer);
        this.characters = new CharacterBillboard.Resources(generated.shadow());
        this.skillShaders = new SkillShaders(generated.pixel());
        this.worldSprites = new WorldSprites();
        this.renderContext = new RenderContext(batch, font, environment, skillShaders, worldSprites);
        SkillVisuals.init(assets, renderContext);

        this.particles = new ParticleEngine();
        this.particleBatch = new ParticleBatch(worldSprites.shader());
        Vfx.ambientDust().play(particles, Anchor.region(0f, 2.5f, -5f,  7f, 2.5f, 1.8f), Channel.AMBIENT);  // back
        Vfx.ambientDust().play(particles, Anchor.region(0f, 2.5f,  3.8f, 7f, 2.5f, 1.5f), Channel.AMBIENT); // fore

        this.vfxManager = new VfxManager(Pixmap.Format.RGBA8888, viewport.getScreenWidth(), viewport.getScreenHeight());
        this.bloomEffect = new BloomEffect();
        bloomEffect.setBaseIntensity(1.0f);
        bloomEffect.setBloomIntensity(0.72f);
        bloomEffect.setBloomSaturation(0.85f);
        bloomEffect.setThreshold(0.64f);
        vfxManager.addEffect(bloomEffect);

        font.setUseIntegerPositions(false);
        font.getData().setScale(viewport.getWorldHeight() / viewport.getScreenHeight());

        this.session = new GameSession();

        inputMux.addProcessor(new KeyboardInputSource(input));
        Gdx.input.setInputProcessor(inputMux);
        Controllers.addListener(new GamepadInputSource(input));

        this.setScreen(new MainMenuScreen(this));
    }

    private void loadAssets(){
        this.assets.queueLoad();
        this.assets.finishLoading();
    }

    public void render(){
        // GLFW can synchronously call resize and render inside a monitor switch.
        // Accept the new bounds, but do not re-enter input or draw a half-created screen.
        if (displaySettings.switching()) return;
        rendering.beginFrame();
        super.render();
        rendering.endFrame();
    }

    @Override
    public void setScreen(Screen newScreen) {
        Screen old = getScreen();
        super.setScreen(newScreen);
        if (old != null) Gdx.app.postRunnable(old::dispose);
    }

    public void dispose(){
        rendering.dispose();
        if(session != null) session.dispose();
        batch.dispose();
        font.dispose();
        screen.dispose();
        if (particleBatch != null) particleBatch.dispose();
        if (worldSprites != null) worldSprites.dispose();
        if (characters != null) characters.dispose();
        if(skillShaders != null) skillShaders.dispose();
        if(generated != null) generated.dispose();
        if(bloomEffect != null) bloomEffect.dispose();
        if(vfxManager != null) vfxManager.dispose();
        environment.dispose();
        assets.dispose();
    }



    @Override
    public void resize(int width, int height) {
        // If the window is minimized on a desktop (LWJGL3) platform, width and height are 0, which causes problems.
        // In that case, we don't resize anything and wait for the window to be a normal size before updating.
        if(width <= 0 || height <= 0) return;

        // Resize your application here. The parameters represent the new window size.
        viewport.update(width, height, true);
        if (vfxManager != null) vfxManager.resize(viewport.getScreenWidth(), viewport.getScreenHeight());
        if (environment != null) environment.resize(viewport.getScreenWidth(), viewport.getScreenHeight());
        super.resize(width, height);
    }



    @Override
    public void resume() {
        // Invoked when your application is resumed after pause.
    }
}
