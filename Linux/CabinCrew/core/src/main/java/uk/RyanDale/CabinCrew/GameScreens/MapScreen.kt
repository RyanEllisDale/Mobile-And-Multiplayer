package uk.RyanDale.CabinCrew.GameScreens

// Imports@
import uk.RyanDale.CabinCrew.ClientSide.CommandIndex
import uk.RyanDale.CabinCrew.ClientSide.PlayerData
import uk.RyanDale.CabinCrew.GameObjects.Character
import uk.RyanDale.CabinCrew.GameObjects.Player
import uk.RyanDale.CabinCrew.Graphics
import uk.RyanDale.CabinCrew.Inputs.Controls
import uk.RyanDale.CabinCrew.Main
import java.nio.ByteBuffer

class MapScreen(main: Main) : GameScreen("MapScreen", main)
{
    // Member Data:
    private lateinit var controls: Controls
    private lateinit var player : Player
    private lateinit var characters : List<Character>

    // Member Functions:
    override fun show()
    {
        // Controls:
        Graphics.SetChatBoxVisibility(true)
        controls = Controls(Graphics.stage)

        // Player:
        player = Player(PlayerData.GetPlayer())
        controls.AddInputReceiver(player)

        // Characters:
        val others = PlayerData.GetOtherPlayers()
        characters = listOf(Character(others[0]), Character(others[1]), Character(others[2]), player)
    }

    override fun HandleData(aCommandIndex: CommandIndex, aGameID: Int, aPayload: ByteArray)
    {
        if (aCommandIndex == CommandIndex.PlayerPositions)
        {
            // De-Serialise Player Position:
            val buffer = ByteBuffer.wrap(aPayload)
            val payloadID = buffer.int
            val x = buffer.float
            val y = buffer.float

            // Update Respective Character:
            val update = characters.find { it.data.ID == payloadID }
            update?.UpdatePosition(x,y)
        }
    }

    override fun Logic(delta : Float)
    {
        controls.Update(delta)
    }

    override fun Draw()
    {
        player.Draw(Graphics.batch)

        for (character in characters)
        {
            character.Draw(Graphics.batch)
        }
    }

    override fun dispose()
    {
        super.dispose()

        controls.dispose()
        for (character in characters)
        {
            character.dispose()
        }
        player.dispose()
    }
}
