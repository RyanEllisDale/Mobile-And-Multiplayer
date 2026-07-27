package uk.RyanDale.CabinCrew.GameScreens

// Imports:
import com.badlogic.gdx.graphics.Color
import uk.RyanDale.CabinCrew.ClientSide.CommandIndex
import uk.RyanDale.CabinCrew.Graphics
import uk.RyanDale.CabinCrew.Main

// Screen that stays until the game is connected to the server
class ConnectionScreen(main: Main) : GameScreen("Connection",main)
{
    // Member Data:
    private var text = "Connecting!"

    override fun show()
    {
        Graphics.SetChatBoxVisibility(false)
    }

    override fun HandleData(aCommandIndex: CommandIndex, aGameID: Int, aPayload: ByteArray)
    {
        text = "Connected!"
        ReplaceScreen(::HUBScreen)
    }

    override fun Draw()
    {
        val center = Graphics.GetHalfWorldDimensions()
        Graphics.DrawText(text,center[0],center[1], Color.WHITE)
    }
}
