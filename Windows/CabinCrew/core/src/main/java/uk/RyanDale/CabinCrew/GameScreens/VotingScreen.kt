package uk.RyanDale.CabinCrew.GameScreens

// Imports:
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import uk.RyanDale.CabinCrew.ClientSide.ByteArrayToInt
import uk.RyanDale.CabinCrew.ClientSide.Client
import uk.RyanDale.CabinCrew.ClientSide.CommandIndex
import uk.RyanDale.CabinCrew.ClientSide.IntToByteArray
import uk.RyanDale.CabinCrew.ClientSide.PlayerData
import uk.RyanDale.CabinCrew.Graphics
import uk.RyanDale.CabinCrew.Main



class VotingScreen(main : Main) : GameScreen("VoteScreen",main)
{
    // Member Data:
    private var selectionMade = false
    private var voteButtons = mutableListOf<TextButton>()

    override fun show()
    {
        // Determine Starting State:
        ConstructOptions()
    }

    // Voting Handling:
    override fun HandleData(aCommandIndex: CommandIndex, aGameID: Int, aPayload: ByteArray)
    {
        if (aCommandIndex == CommandIndex.TiedVote) {
            Graphics.AddMessageToChat("Voting Was A Tie! No Players Were Voted Out!") }
        else if (aCommandIndex == CommandIndex.SuccessfulVote) { PlayerData.KillPlayer(
            ByteArrayToInt(aPayload)
        ) }
    }

    override fun Draw()
    {
        // Draw Data:
        val player = PlayerData.GetPlayer()
        val worldDimensions = Graphics.GetWorldDimensions()

        //Drawing Screen Data
        Graphics.DrawText("Voting:",worldDimensions[0] / 2, worldDimensions[1] - 20f);
        Graphics.DrawText("You are: ${player.name}: and you are the: ${player.type}", worldDimensions[0] / 2, 80f)

        // IF we are DEAD:
        if (player.alive == false)
        {
            Graphics.DrawText("You are Dead, your spirit is left to wander across the village in despair, Waiting...", worldDimensions[0] / 2, worldDimensions[1] / 2)
            return
        }

        // Drawing Player Name For Votes:
        var index = 0
        for (otherPlayer in PlayerData.GetOtherPlayers())
        {
            Graphics.DrawText("Player: ${otherPlayer.name}: ",
                worldDimensions[0] - 20f - 360f, worldDimensions[1] - (80f + (100f * index)), otherPlayer.colour)
            index = index + 1
        }
    }

    // vote buttons
    private fun ConstructOptions()
    {
        if (PlayerData.GetPlayer().alive == false)
        {
            return
        }

        val currentSkin = Graphics.GetCurrentSkin()
        val worldDimensions = Graphics.GetWorldDimensions()


        var index = 0
        for (otherPlayer in PlayerData.GetOtherPlayers())
        {
            // Filter Out Dead Players:
            // Marks them as dead with a label
            if (otherPlayer.alive == false)
            {
                val label = Label("Dead",currentSkin)
                label.x = worldDimensions[0] - label.width - 20f
                label.y = worldDimensions[1] - label.height - 20f - (index * 100f)
                AddActorToStage(label)
                index = index + 1
                continue
            }

            // Giving the vote action button to alive members
            val voteButton = TextButton("   Vote   ", currentSkin)
            voteButton.x = worldDimensions[0] - voteButton.width - 20f
            voteButton.y = worldDimensions[1] - voteButton.height - 20f - (index * 100f)
            voteButton.addListener(object : ChangeListener()
            {
                public override fun changed(event: ChangeEvent?, actor: Actor?)
                {
                    // Voting:
                    if (selectionMade == false)
                    {
                        Client.WriteTCP(CommandIndex.CastVote, IntToByteArray(otherPlayer.ID))
                        voteButton.setText("   Undo   ")
                        Graphics.AddMessageToChat("You Have Voted Player: ${otherPlayer.name}", Color.YELLOW)
                        for (button in voteButtons)
                        {
                            if (button == voteButton)
                            {
                                continue
                            }

                            button.isVisible = false
                            button.isDisabled = true
                        }
                        selectionMade = true
                        return
                    }

                    // Undoing:
                    Client.WriteTCP(CommandIndex.UndoVote, IntToByteArray(otherPlayer.ID))
                    for (button in voteButtons)
                    {
                        button.setText("   Vote   ")
                        button.isVisible = true
                        button.isDisabled = false
                    }
                    selectionMade = false
                }
            })
            voteButtons.add(voteButton)
            AddActorToStage(voteButton)

            index = index + 1
        }
    }
}
