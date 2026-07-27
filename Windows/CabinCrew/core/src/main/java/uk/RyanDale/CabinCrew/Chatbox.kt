package uk.RyanDale.CabinCrew

// Imports:
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.scenes.scene2d.Group
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.TextField
import com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldListener
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.Disposable
import uk.RyanDale.CabinCrew.ClientSide.ByteToColour
import uk.RyanDale.CabinCrew.ClientSide.Client
import uk.RyanDale.CabinCrew.ClientSide.ClientReceiver
import uk.RyanDale.CabinCrew.ClientSide.ColourToByte
import uk.RyanDale.CabinCrew.ClientSide.CommandIndex
import uk.RyanDale.CabinCrew.ClientSide.PlayerData
import java.util.concurrent.ConcurrentLinkedQueue


// https://javadoc.io/doc/com.badlogicgames.gdx/gdx/1.2.0/com/badlogic/gdx/scenes/scene2d/Actor.html
// https://libgdx.com/wiki/graphics/2d/scene2d/scene2d

data class ChatMessage(val text : String, val colour : Color = Color.YELLOW)
class Chatbox() : Group(), Disposable, ClientReceiver
{
    // Dimensions:
    private val maxWidth = 340f
    private val maxHeight = 640f
    private val spacing = 40f
    private val layout = GlyphLayout()

    // Chat Data:
    private val chatLog = ConcurrentLinkedQueue<ChatMessage>()

    // Draw Data:
    private var font : BitmapFont = BitmapFont()
    private val skin = Skin(Gdx.files.internal("ui/golden/golden-ui-skin.json"))
    private val pixmap = Pixmap(1, 1, Pixmap.Format.RGBA8888)
    private val blackPixel = Texture(pixmap)
    private val alphaBlack = Color(0f, 0f, 0f, 0.5f)

    // Initialization Block:
    init
    {
        // Client:
        Client.AddReceiver("Chat",this)

        // Font:
        font.setUseIntegerPositions(true)
        font.data.setScale(720f / Gdx.graphics.height * 2)
        font.color = Color.GOLD

        // Label
        val label = Label("Chat:",skin)
        label.setPosition(spacing,maxHeight + spacing)

        // Create the text field
        val textField = TextField("", skin)
        textField.setPosition(spacing, spacing * 2)
        textField.setSize(maxWidth - (spacing * 2), 40f)

        // Add listener to detect Enter key
        textField.setTextFieldListener(object : TextFieldListener
        {
            override fun keyTyped(textField: TextField, c: Char)
            {
                if (c == '\r' || c == '\n') // Enter
                {
                    val player = PlayerData.GetPlayer()
                    val message = player.name + ": " + textField.text
                    Client.WriteTCP(CommandIndex.ChatMessage, byteArrayOf(ColourToByte(player.colour)) + message.toByteArray())
                    textField.text = ""
                }
            }
        })
        addActor(label)
        addActor(textField)

        pixmap.setColor(Color.BLACK)
        pixmap.fill()
    }


    // Draws The Actor
    override fun draw(batch: Batch, parentAlpha : Float)
    {
        super.draw(batch, parentAlpha)

        // Background:
        batch.color = alphaBlack
        batch.draw(blackPixel, spacing, spacing, maxWidth, maxHeight)

        // Messages:
        var yCursor = spacing + maxHeight
        for (message in chatLog)
        {
            font.color = message.colour
            layout.setText(font, message.text, font.color, maxWidth, Align.left, true)
            font.draw(batch, layout, spacing, yCursor)
            yCursor -= layout.height + spacing
        }
    }

    override fun dispose()
    {
        font.dispose()
        skin.dispose()
        pixmap.dispose()
        blackPixel.dispose()
    }

    override fun HandleData(aCommandIndex: CommandIndex, aGameID: Int, aPayload: ByteArray)
    {
        val colour = ByteToColour(aPayload[0])
        val text = String(aPayload.copyOfRange(1, aPayload.size))
        AddMessage(text,colour)
    }

    // Adds newest message and filters out messages as chat becomes full
    public fun AddMessage(aMessage : String, aColour : Color = Color.YELLOW)
    {
        chatLog.add(ChatMessage(aMessage, aColour))

        // Determine Height:
        var totalHeight = 0f
        for (message in chatLog)
        {
            layout.setText(font, message.text, message.colour, maxWidth, Align.left, true)
            totalHeight += layout.height + spacing
        }

        // Filter Height:
        while (totalHeight > maxHeight)
        {
            chatLog.poll()
        }
    }

    public fun Clear()
    {
        chatLog.clear()
    }

}
