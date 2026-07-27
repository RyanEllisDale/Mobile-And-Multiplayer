package uk.RyanDale.CabinCrew.GameScreens

// Imports:
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import uk.RyanDale.CabinCrew.ClientSide.CommandIndex
import uk.RyanDale.CabinCrew.ClientSide.PlayerData
import uk.RyanDale.CabinCrew.GameObjects.PlayerType
import uk.RyanDale.CabinCrew.Graphics
import uk.RyanDale.CabinCrew.Main

class EndScreen(main: Main) : GameScreen("EndScreen",main)
{
    // Member Data:
    private val player = PlayerData.GetPlayer()
    private var villagersWon : Boolean? = null

    override fun show()
    {
        // Return To HUB Button:
        val returnButton = TextButton("   End   ", Graphics.GetCurrentSkin())
        returnButton.x = 20f
        returnButton.y = 20f
        returnButton.addListener(object : ChangeListener()
        {
            // Exit Program when this button is pressed
            public override fun changed(event: ChangeEvent?, actor: Actor?)
            {
                main.ResetToHUB()
            }
        })
        AddActorToStage(returnButton)
    }

    // End Of Games:
    // Werewolf Win or Villager Win
    override fun HandleData(aCommandIndex: CommandIndex, aGameID: Int, aPayload: ByteArray)
    {
        // Werewolves win by having same or more numbers than villagers
        // Payload - Werewolf ID
        if (aCommandIndex == CommandIndex.WerewolfWin)
        {
            val werewolf = PlayerData.GetTotalPlayers().find { it.type == PlayerType.Werewolf }
            val message = "Werewolves won by numbers! ${werewolf?.name} was the werewolf!"
            Graphics.AddMessageToChat(message)
            villagersWon = false
        }
        // Villagers win by voting out werewolf
        // Payload Werewolf ID
        else if (aCommandIndex == CommandIndex.VillagerWin)
        {
            val werewolf = PlayerData.GetTotalPlayers().find { it.type == PlayerType.Werewolf }
            val message = "Villagers Won By Voting Out The Werewolf! ${werewolf?.name} was the werewolf!"
            Graphics.AddMessageToChat(message)
            villagersWon = true
        }
    }

    override fun Draw()
    {
        if (villagersWon == null) { return }

        // Basic Screen Data:
        val dimensions = Graphics.GetWorldDimensions()
        Graphics.DrawText("End:",dimensions[0] / 2,dimensions[1] - 20f)
        Graphics.DrawText("You were: ${player.name}: and were are the: ${player.type}", dimensions[0] / 2, 80f)

        // Villagers Won:
        if (villagersWon == true)
        {
            Graphics.DrawText("Villagers Won!", dimensions[0] /2, 120f)
            return
        }

        // Werewolves Won:
        Graphics.DrawText("Werewolf Won!", dimensions[0] / 2, 120f)
    }
}
