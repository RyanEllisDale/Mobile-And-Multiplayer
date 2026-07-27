package uk.RyanDale.CabinCrew

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.utils.viewport.FitViewport


// Imports:

object Graphics
{
    // Member Data:
    public val batch: SpriteBatch = SpriteBatch()
    public val viewport: FitViewport = FitViewport(1280f, 720f)
    public val stage: Stage = Stage(viewport, batch)
    private var chatbox = Chatbox()
    private val font = BitmapFont()
    private var skin = Skin(Gdx.files.internal("ui/golden/golden-ui-skin.json"))

    // Initialization:
    init
    {
        // Font:
        font.setUseIntegerPositions(false)
        font.data.setScale((viewport.worldHeight / Gdx.graphics.height) * 2f)
        font.color = Color.WHITE

        // Stage:
        stage.addActor(chatbox)
        Gdx.input.setInputProcessor(stage);
    }

    public fun Reset()
    {
        stage.clear()
        Gdx.input.setInputProcessor(stage);
        chatbox = Chatbox()
        stage.addActor(chatbox)
    }

    public fun DrawText(aText : String, aX : Float, aY : Float, aColour : Color = Color.YELLOW)
    {
        font.color = aColour
        font.draw(batch,aText,aX,aY)
    }

    public fun SetChatBoxVisibility(aVisible : Boolean) { chatbox.isVisible = aVisible }
    public fun AddMessageToChat(aMessage: String, aColour : Color = Color.YELLOW) { chatbox.AddMessage(aMessage, aColour) }

    public fun GetWorldDimensions() : Array<Float> { return arrayOf<Float>(viewport.worldWidth, viewport.worldHeight) }
    public fun GetHalfWorldDimensions() : Array<Float> { return arrayOf<Float>(viewport.worldWidth / 2, viewport.worldHeight / 2) }
    public fun GetCurrentSkin() : Skin { return skin }
}
