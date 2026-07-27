package uk.RyanDale.CabinCrew.GameScreens

// Imports:
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import uk.RyanDale.CabinCrew.ClientSide.ByteArrayToInt
import uk.RyanDale.CabinCrew.ClientSide.Client
import uk.RyanDale.CabinCrew.ClientSide.CommandIndex
import uk.RyanDale.CabinCrew.ClientSide.IntToByteArray
import uk.RyanDale.CabinCrew.ClientSide.PlayerData
import uk.RyanDale.CabinCrew.GameObjects.PlayerType
import uk.RyanDale.CabinCrew.Graphics
import uk.RyanDale.CabinCrew.Main

enum class NightTimeState
{
    Wait,
    Attack,
    Protect,
    See;
}


class NightScreen(main : Main) : GameScreen("NightScreen",main)
{
    // Member Data:
    private var state = NightTimeState.Wait
    private var actionButtons = mutableListOf<TextButton>()

    override fun show()
    {
        // Determine Starting State:
        ConstructOptions()
    }

    override fun HandleData(aCommandIndex: CommandIndex, aGameID: Int, aPayload: ByteArray)
    {
        // Night Time Information:

        // Doctor Saving Werewolf Target:
        // Payload - ID : Int
        if (aCommandIndex == CommandIndex.DoctorSavingTarget)
        {
            val playerID = ByteArrayToInt(aPayload)
            val target = PlayerData.FindPlayer(playerID)

            val chatMessage = "Player ${target?.name} was attacked by werewolved last night! However, Luckily the doctor saved them!"
            Graphics.AddMessageToChat(chatMessage)
        }

        // Werewolf Killing someone:
        // Payload - ID : Int
        else if (aCommandIndex == CommandIndex.WerewolfKillingTarget)
        {
            val playerID = ByteArrayToInt(aPayload)
            val target = PlayerData.FindPlayer(playerID)

            val chatMessage = "player ${target?.name} was killed by werewolves last night!"
            Graphics.AddMessageToChat(chatMessage)

            PlayerData.KillPlayer(playerID)
        }

        // Seer result:
        // Payload - Targets ID
        else if (aCommandIndex == CommandIndex.SeerSeeingTarget)
        {
            val playerID = ByteArrayToInt(aPayload)
            val target = PlayerData.FindPlayer(playerID)

            val chatMessage = "You are the Seer: ${target?.name} Is the : ${target?.type}"
            Graphics.AddMessageToChat(chatMessage)
        }

        // Switch to day time
        else if (aCommandIndex == CommandIndex.LoadDayTime) { ReplaceScreen(::MapScreen) }
    }

    override fun Draw()
    {
        // Draw Data:
        val player = PlayerData.GetPlayer()
        val worldDimensions = Graphics.GetWorldDimensions()

        Graphics.DrawText("Night Time:", worldDimensions[0] / 2, worldDimensions[1] - 20f)
        Graphics.DrawText("You are: ${player.name}: and you are the: ${player.type}", worldDimensions[0] / 2, 80f)

        // DEAD:
        if (player.alive == false)
        {
            Graphics.DrawText("You are Dead, your spirit is left to wander across the village in despair, Waiting...", worldDimensions[0] / 2, worldDimensions[1] / 2)
            return
        }

        // Villager:
        if (player.type == PlayerType.Villager)
        {
            Graphics.DrawText("You are the villager, asleep during the night, Waiting...", worldDimensions[0] / 2, worldDimensions[1] / 2)
            return
        }

        // Drawing Other Players Names for Voting:
        var index = 0
        for (otherPlayer in PlayerData.GetOtherPlayers())
        {
            Graphics.DrawText("Player: ${otherPlayer.name}: ",
                worldDimensions[0] - 20f - 360f, worldDimensions[1] - (80f + (100f * index)), otherPlayer.colour)
            index = index + 1
        }

        // Adding Doctors name so they can save themself
        if (player.type == PlayerType.Doctor)
        {
            Graphics.DrawText("Player: ${player.name}: ",
                worldDimensions[0] - 20f - 360f, worldDimensions[1] - (80f + (100f * index)), player.colour)
        }
    }

    private fun ConstructOptions()
    {
        val player = PlayerData.GetPlayer()

        // Ignore Options if dead or villager:
        if (player.alive == false || player.type == PlayerType.Villager)
        {
            state = NightTimeState.Wait
            return
        }

        // Determining Action Button Text and Nightime State
        var actionButtonText = "   Action   "
        when (player.type)
        {
            PlayerType.Werewolf ->
            {
                actionButtonText = "   Kill   "
                state = NightTimeState.Attack
            }
            PlayerType.Doctor ->
            {
                actionButtonText = "   Save   "
                state = NightTimeState.Protect
            }
            PlayerType.Seer ->
            {
                actionButtonText = "   See   "
                state = NightTimeState.See
            }
            else -> {}
        }

        // Creating Action Buttons / Dead Labels For Other Players:
        // Selection:
        var index = 0

        val worldDimensions = Graphics.GetWorldDimensions()
        val currentSkin = Graphics.GetCurrentSkin()

        for (otherPlayer in PlayerData.GetOtherPlayers())
        {
            // Add Dead Labels to dead players:
            if (otherPlayer.alive == false)
            {
                val label = Label("Dead",currentSkin)
                label.x = worldDimensions[0] - label.width - 20f
                label.y =  worldDimensions[1] - label.height - 20f - (index * 100f)
                AddActorToStage(label)
                index = index + 1
                continue
            }

            // Action Button:
            val actionButton = TextButton(actionButtonText, currentSkin)
            actionButton.x = worldDimensions[0] - actionButton.width - 20f
            actionButton.y =  worldDimensions[1] - actionButton.height - 20f - (index * 100f)
            actionButton.addListener(object : ChangeListener()
            {
                public override fun changed(event: ChangeEvent?, actor: Actor?)
                {
                    val chatMessage = "You Have Chosen Player: ${otherPlayer.name} and you are the : ${player.type}"
                    Graphics.AddMessageToChat(chatMessage)
                    Client.WriteTCP(CommandIndex.NightTimeInput, IntToByteArray(otherPlayer.ID))

                    for (button in actionButtons)
                    {
                        button.isVisible = false
                        button.isDisabled = true
                    }
                }
            })
            actionButtons.add(actionButton)
            AddActorToStage(actionButton)

            index = index + 1
        }

        // Adding option for doctor to save themself:
        if (player.type == PlayerType.Doctor)
        {
            // Action Button:
            val actionButton = TextButton(actionButtonText, currentSkin)
            actionButton.x =  worldDimensions[0] - actionButton.width - 20f
            actionButton.y = worldDimensions[1] - actionButton.height - 20f - (index * 100f)
            actionButton.addListener(object : ChangeListener()
            {
                public override fun changed(event: ChangeEvent?, actor: Actor?)
                {
                    val chatMessage = "You Have Chosen Player: ${player.name} and you are the : ${player.type}"
                    Graphics.AddMessageToChat(chatMessage)
                    Client.WriteTCP(CommandIndex.NightTimeInput, IntToByteArray(player.ID))

                    for (button in actionButtons)
                    {
                        button.isVisible = false
                        button.isDisabled = true
                    }
                }
            })
            actionButtons.add(actionButton)
            AddActorToStage(actionButton)
        }
    }
}
