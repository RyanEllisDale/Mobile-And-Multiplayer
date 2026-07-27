package uk.RyanDale.CabinCrew.GameScreens

// Imports
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.HorizontalGroup
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.ui.VerticalGroup
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import uk.RyanDale.CabinCrew.ClientSide.ByteArrayToInt
import uk.RyanDale.CabinCrew.ClientSide.Client
import uk.RyanDale.CabinCrew.ClientSide.CommandIndex
import uk.RyanDale.CabinCrew.Graphics
import uk.RyanDale.CabinCrew.Main

// Small Data class to store the requested game data from the server's hub
// data class HUBGame(var ID: Int = 0, var availability : String = "BUSY", var playerCount : Byte = 0)

class HUBScreen(main : Main) : GameScreen("HUB", main)
{
    // Member Data:
    private var verticalGroup = VerticalGroup()
    private var input = false

    // Handles dealing with getting into a game from the server's hub
    override fun HandleData(aCommandIndex: CommandIndex, aGameID: Int, aPayload: ByteArray)
    {
        // Receiving HUB Data: NumberOfServers, Availability, Player Counts
        if (aCommandIndex == CommandIndex.ProvideHUBInformation) { RegisterReceivedHUBInformation(aPayload) }
        // Failure to join game instance
        else if (aCommandIndex == CommandIndex.DenialToJoinGameInstance)
        {
            println("Attempt to join game has failed, game may have become full")
            RequestHUBInformation()
        }
        // Successfully joined game!
        //Payload - Game ID Int
        else if (aCommandIndex == CommandIndex.SuccessfullyJoinGameInstance)
        {
            Client.gameID = ByteArrayToInt(aPayload)
            ReplaceScreen(::WaitScreen)
        }
    }

    override fun show()
    {
        Graphics.SetChatBoxVisibility(false)
        val currentSkin = Graphics.GetCurrentSkin()
        val worldDimensions = Graphics.GetWorldDimensions()

        // Screen Title:
        val titleLabel = Label("HUB Menu: ", currentSkin)
        titleLabel.x = 20f
        titleLabel.y =worldDimensions[1] - titleLabel.height - 20f
        AddActorToStage(titleLabel)

        // Exit Button:
        val exitButton = TextButton("   Quit   ", currentSkin)
        exitButton.x = 20f
        exitButton.y = 20f
        exitButton.addListener(object : ChangeListener()
        {
            // Exit Program when this button is pressed
            public override fun changed(event: ChangeEvent?, actor: Actor?)
            {
                println("Goodbye!")
                Gdx.app.exit()
            }
        })
        AddActorToStage(exitButton)

        // Refresh Button
        val refreshButton = TextButton("Refresh", currentSkin)
        refreshButton.x = worldDimensions[0] - refreshButton.width - 20f
        refreshButton.y = worldDimensions[1] - refreshButton.height - 20f
        refreshButton.addListener(object : ChangeListener()
        {
            // Refreshes HUB Information
            public override fun changed(event: ChangeEvent?, actor: Actor?)
            {
                // Send a request to the server to receive the current data on game instances:
                RequestHUBInformation()
                input = false
            }
        })
        AddActorToStage(refreshButton)

        // Send a request to the server to receive the current data on game instances:
        RequestHUBInformation()
    }

    // Ask For Available Servers
    private fun RequestHUBInformation()
    {
        println("HUBScreen: Requested HUB Information !")
        Client.WriteTCP(CommandIndex.ProvideHUBInformation, ByteArray(0))
    }

    // Overrides hub information with new payload:
        // Payload format:
        // 1st byte - how many servers there are (data.message[0].toInt())
        // the next two bytes are for each server, 1 being availability, the other player count
    private fun RegisterReceivedHUBInformation(aPayload: ByteArray)
    {
        // First index of message is the amount of games:
        val currentSkin = Graphics.GetCurrentSkin()
        val worldDimensions = Graphics.GetWorldDimensions()

        val numberOfGames = aPayload[0].toInt()
        verticalGroup.clear()

        // HUB Games:
        var pointer = 1
        for (i in 0..<numberOfGames)
        {
            // Decode payload:
            var available = "Busy"
            if (aPayload[pointer] == 1.toByte()) { available = "WAITING!" }
            pointer++

            var playerCount = aPayload[pointer]
            pointer++

            // Make Horizontal Group to add to vertical group:
            val horizontalGroup = HorizontalGroup()
            horizontalGroup.space(20f)

            horizontalGroup.addActor(Label("HUB Game: $i",currentSkin))
            horizontalGroup.addActor(Label("Player Count: $playerCount", currentSkin))
            horizontalGroup.addActor(Label("STATUS: $available", currentSkin))

            // Join Button:
            if (available == "WAITING!")
            {
                val joinButton = TextButton("    Join    ", currentSkin)
                joinButton.addListener(object : ChangeListener() {
                    // Sends a request to join that hub once pressed
                    public override fun changed(event: ChangeEvent?, actor: Actor?) {
                        if (input == false) {
                            Client.WriteTCP(CommandIndex.RequestToJoinGameInstance, i.toByte())
                            input = true
                        }
                    }
                })
                horizontalGroup.addActor(joinButton)
            }

            verticalGroup.addActor(horizontalGroup)
        }

        // Vertical Group Positioning:
        verticalGroup.space(20f)
        verticalGroup.pack()
        verticalGroup.y = ((worldDimensions[1] - verticalGroup.height) / 2f) - 30f
        verticalGroup.x = worldDimensions[0] - verticalGroup.width- 20f
        AddActorToStage(verticalGroup)
    }
}
