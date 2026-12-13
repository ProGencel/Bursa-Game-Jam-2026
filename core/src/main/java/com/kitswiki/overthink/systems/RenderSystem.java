package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.GameSession.DreamEvent;
import com.kitswiki.overthink.components.*;
import com.kitswiki.overthink.utils.TurkishFont;

import static com.kitswiki.overthink.utils.Constants.UNIT_SCALE;

public class RenderSystem extends IteratingSystem {

    private static final Color MINT = Color.valueOf("b9f9dc");
    private static final Color GOLD = Color.valueOf("ffdc9d");
    private static final Color CORAL = Color.valueOf("ff9296");
    private static final float WORLD_WIDTH = 36f;
    private static final float WORLD_HEIGHT = 24f;
    private static final float CAMERA_ZOOM = 1f / 1.2f;
    private static final int MAX_CAPTIONS = 7;

    private final GameSession session;
    private final Entity kid;
    private final Entity logic;
    private final Entity sense;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final SpriteBatch batch = new SpriteBatch();
    private final Viewport viewport = new FitViewport(WORLD_WIDTH, WORLD_HEIGHT, camera);
    private final OrthogonalTiledMapRenderer mapRenderer;
    private final BitmapFont font = TurkishFont.create();
    private final GlyphLayout caption = new GlyphLayout();
    private final Rectangle[] captions = new Rectangle[MAX_CAPTIONS];
    private final Rectangle labelBounds = new Rectangle();
    private final Texture pixel;
    private final TextureRegion markedThought;
    private final Array<Effect> effects = new Array<>();
    private final Array<Entity> thoughts = new Array<>();
    private float shake;
    private float visualTime;
    private int captionCount;

    public RenderSystem(GameSession session, Texture pixel, Entity kid, Entity logic, Entity sense) {
        super(Family.all(TextureComponent.class, TransformComponent.class).get());
        this.session = session;
        this.kid = kid;
        this.logic = logic;
        this.sense = sense;
        this.pixel = pixel;
        markedThought = new TextureRegion(session.getAssetManager().get("dream/thought_solved.png", Texture.class));
        TiledMap map = session.getAssetManager().get("tiled/world.tmx");
        mapRenderer = new OrthogonalTiledMapRenderer(map, UNIT_SCALE, batch);
        font.setUseIntegerPositions(false);
        font.getData().setScale(1f / 29f);
        camera.zoom = CAMERA_ZOOM;
        for(int index = 0; index < captions.length; index++) captions[index] = new Rectangle();
        camera.position.set(WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f, 0f);
        camera.update();
    }

    public void onEvent(DreamEvent event) {
        if(event.type == GameSession.EventType.HIT) shake = 0.24f;
        if(event.type == GameSession.EventType.SHOT || event.type == GameSession.EventType.SOLVE
            || event.type == GameSession.EventType.POP || event.type == GameSession.EventType.HIT)
            effects.add(new Effect(event));
    }

    @Override
    public void update(float deltaTime) {
        visualTime += deltaTime;
        var focus = (session.localPlayerId == 0 ? logic : sense).getComponent(TransformComponent.class).position;
        camera.position.set(cameraAxis(focus.x, WORLD_WIDTH), cameraAxis(focus.y, WORLD_HEIGHT), 0f);
        viewport.apply();
        if(shake > 0f)
        {
            camera.position.add(MathUtils.sin(visualTime * 124f) * shake * 0.6f,
                                MathUtils.cos(visualTime * 91f) * shake * 0.35f, 0f);
            camera.update();
        }
        mapRenderer.setView(camera);
        mapRenderer.render();

        batch.begin();
        captionCount = 0;
        thoughts.clear();
        drawEntity(kid);
        super.update(deltaTime);
        for(Entity entity : thoughts) if(entity.getComponent(BubbleComponent.class).marked) drawThought(entity);
        for(Entity entity : thoughts) if(!entity.getComponent(BubbleComponent.class).marked) drawThought(entity);
        for(int index = effects.size - 1; index >= 0; index--)
        {
            Effect effect = effects.get(index);
            drawEffect(effect);
            effect.age += deltaTime;
            if(effect.age >= effect.duration) effects.removeIndex(index);
        }
        batch.end();

        shake = Math.max(0f, shake - deltaTime);
    }

    private float cameraAxis(float focus, float worldSize) {
        float halfView = worldSize * CAMERA_ZOOM / 2f;
        float middle = worldSize / 2f;
        float offset = focus - middle;
        float pan = Math.copySign(Math.max(0f, Math.abs(offset) - halfView * 0.65f), offset);
        return MathUtils.clamp(middle + pan, halfView, worldSize - halfView);
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        if(entity != kid) drawEntity(entity);
    }

    private void drawEntity(Entity entity) {
        Vector2 position = entity.getComponent(TransformComponent.class).position;
        BubbleComponent bubble = entity.getComponent(BubbleComponent.class);
        BulletComponent bullet = entity.getComponent(BulletComponent.class);
        AnimationComponent animation = entity.getComponent(AnimationComponent.class);
        TextureRegion sprite = entity.getComponent(TextureComponent.class).region;
        boolean facingLeft = false;

        if(animation != null && animation.clip != null)
        {
            sprite = animation.clip.getKeyFrame(animation.time);
            facingLeft = animation.getDirection() == AnimationComponent.Direction.LEFT;
        }

        if(bullet != null)
        {
            float w = sprite.getRegionWidth() * UNIT_SCALE * bullet.scale;
            float h = sprite.getRegionHeight() * UNIT_SCALE * bullet.scale;
            batch.draw(sprite, position.x - w / 2f, position.y - h / 2f, w / 2f, h / 2f,
                       w, h, 1f, 1f, bullet.angle);
            return;
        }

        if(bubble != null)
        {
            thoughts.add(entity);
            if(bubble.marked) sprite = markedThought;
        }
        drawCentered(sprite, position.x, position.y, facingLeft);
        if(entity == kid && (session.won || session.choosingUpgrade()))
        {
            font.setColor(GOLD);
            font.draw(batch, "Z z z", position.x + 0.35f, position.y + 0.95f + 0.18f * MathUtils.sin(visualTime * 3f));
        }
    }

    private void drawCentered(TextureRegion sprite, float x, float y, boolean flip) {
        if(sprite == null) return;
        float w = sprite.getRegionWidth() * UNIT_SCALE;
        float h = sprite.getRegionHeight() * UNIT_SCALE;
        batch.draw(sprite, flip ? x + w / 2f : x - w / 2f, y - h / 2f, flip ? -w : w, h);
    }

    private void drawThought(Entity entity) {
        if(captionCount == MAX_CAPTIONS) return;
        BubbleComponent bubble = entity.getComponent(BubbleComponent.class);
        Vector2 position = entity.getComponent(TransformComponent.class).position;
        font.setColor(bubble.marked ? MINT : GOLD);
        String[] labels = bubble.marked ? BubbleComponent.THOUGHTS : BubbleComponent.SYMBOLS;
        caption.setText(font, labels[bubble.thoughtId]);
        float left = camera.position.x - WORLD_WIDTH * camera.zoom / 2f;
        float right = camera.position.x + WORLD_WIDTH * camera.zoom / 2f;
        if(position.x < left || position.x > right) return;
        float x = MathUtils.clamp(position.x - caption.width / 2f, left + 0.25f, right - caption.width - 0.25f);
        float y = position.y + 1.02f;
        labelBounds.set(x - 0.12f, y - caption.height - 0.14f, caption.width + 0.24f, caption.height + 0.31f);
        for(int index = 0; index < captionCount; index++)
            if(captions[index].overlaps(labelBounds)) return;
        captions[captionCount++].set(labelBounds);
        batch.setColor(0.08f, 0.08f, 0.17f, 0.96f);
        batch.draw(pixel, labelBounds.x, labelBounds.y, labelBounds.width, labelBounds.height);
        batch.setColor(Color.WHITE);
        font.draw(batch, caption, x, y);
    }

    private void drawEffect(Effect effect) {
        DreamEvent event = effect.event;
        float progress = effect.age / effect.duration;
        Color color = switch(event.type) {
            case HIT -> CORAL;
            case SHOT -> GOLD;
            default -> MINT;
        };
        batch.setColor(color.r, color.g, color.b, 1f - progress);
        if(event.type == GameSession.EventType.SHOT)
        {
            float x = event.x;
            float y = event.y;
            batch.draw(pixel, x - 0.15f, y - 0.055f, 0.3f, 0.11f);
            batch.draw(pixel, x - 0.055f, y - 0.15f, 0.11f, 0.3f);
        }
        else
        {
            for(int index = 0; index < 8; index++)
            {
                float radius = MathUtils.lerp(0.32f, 0.97f, progress);
                float angle = index * 45f;
                batch.draw(pixel, event.x + MathUtils.cosDeg(angle) * radius,
                           event.y + MathUtils.sinDeg(angle) * radius, 0.09f, 0.09f);
            }
        }
        batch.setColor(Color.WHITE);
        if(event.type == GameSession.EventType.POP)
        {
            font.setColor(MINT.r, MINT.g, MINT.b, 1f - progress);
            font.draw(batch, "+" + GameSession.SLEEP_PER_KILL + "%", event.x - 0.36f, event.y + 0.7f + progress * 0.6f);
        }
    }

    public void unproject(Vector2 screenPosition) {
        viewport.unproject(screenPosition);
    }

    public void resize(int width, int height) {
        viewport.update(width, height);
    }

    public void dispose() {
        font.dispose();
        mapRenderer.dispose();
        batch.dispose();
    }

    private static class Effect {
        final DreamEvent event;
        final float duration;
        float age;

        Effect(DreamEvent event) {
            this.event = event;
            duration = event.type == GameSession.EventType.SHOT ? 0.1f : 0.52f;
        }
    }
}
