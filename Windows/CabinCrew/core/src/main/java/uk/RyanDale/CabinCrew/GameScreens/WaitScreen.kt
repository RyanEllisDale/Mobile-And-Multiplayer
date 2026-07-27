package uk.RyanDale.CabinCrew.GameScreens

// Imports:
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import uk.RyanDale.CabinCrew.ClientSide.Client
import uk.RyanDale.CabinCrew.ClientSide.CommandIndex
import uk.RyanDale.CabinCrew.ClientSide.IntToByteArray
import uk.RyanDale.CabinCrew.ClientSide.PlayerData
import uk.RyanDale.CabinCrew.Graphics
import uk.RyanDale.CabinCrew.Main

class WaitScreen(main : Main) : GameScreen("WaitScreen", main)
{
    override fun show()
    {
        val currentSkin = Graphics.GetCurrentSkin()

        // back Button:
        val backButton = TextButton("   Back   ", currentSkin)
        backButton.x = 20f
        backButton.y = 20f
        backButton.addListener(object : ChangeListener()
        {
            // Exit Program when this button is pressed
            public override fun changed(event: ChangeEvent?, actor: Actor?)
            {
                val tempID = Client.gameID
                Client.gameID = -1
                Client.WriteTCP(CommandIndex.ClientLeaveGame, IntToByteArray(tempID))
                ReplaceScreen(::HUBScreen)
            }
        })
        AddActorToStage(backButton)
    }

    // Start Game:
    override fun HandleData(aCommandIndex: CommandIndex, aGameID: Int, aPayload: ByteArray)
    {
        if (aCommandIndex == CommandIndex.GameStart) { main.StartGame() }
    }

    override fun Draw()
    {
        val worldCenter = Graphics.GetHalfWorldDimensions()
        Graphics.DrawText("Waiting!", worldCenter[0], (worldCenter[1] * 2) - 20f);
        Graphics.DrawText("Players: ${PlayerData.GetPlayersConnected()} / 4", worldCenter[0], worldCenter[1])
    }
}
