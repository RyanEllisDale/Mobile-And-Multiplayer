package uk.RyanDale.CabinCrew.GameObjects

// Imports:
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import uk.RyanDale.CabinCrew.ClientSide.Client
import uk.RyanDale.CabinCrew.ClientSide.CommandIndex
import uk.RyanDale.CabinCrew.ClientSide.FloatToByteArray
import uk.RyanDale.CabinCrew.ClientSide.IntToByteArray
import uk.RyanDale.CabinCrew.ClientSide.PlayerData
import uk.RyanDale.CabinCrew.Graphics
import uk.RyanDale.CabinCrew.Inputs.InputData
import uk.RyanDale.CabinCrew.Inputs.InputReceiver

// Different Types of players:
// Enum convertible to and from byte for payload data,
// Determines available actions, Visuals, And win/loss
enum class PlayerType(val type : Byte)
{
    Villager(0),
    Werewolf(1),
    Doctor(2),
    Seer(3);

    // Byte Conversion:
    companion object
    {
        fun fromByte(value: Byte): PlayerType
        {
            return entries.find { it.type == value }
                ?: return Villager
        }
    }
}

// Small Class To hold all player data for all players of game,
// playerName is a unique name that the server determines upon game start
// playerID is the sent Port data from the server,
// Player type is what type of character the player is (villager, werewolf, etc)
// Colour is a unique colour to help distinguish Players
data class PlayerInformation (var ID : Int = 0, var type: PlayerType = PlayerType.Villager,
          var colour : Color = Color.WHITE, var name : String = "Default", var alive : Boolean = true)


// Visual Class to represent a character for a player,
// single player class for this game's player extends from this class
open class Character(val data : PlayerInformation) : GameObject()
{
    // Initialization Block:
    init
    {
        // Texture:
        texture = Texture("Player.png")
    }

    // Draw
    override fun Draw(aSpriteBatch: SpriteBatch)
    {
        // Don't draw if current player is still alive,
        // Alive players can't see dead players
        if (data.alive == false && (PlayerData.GetPlayer().alive == true)) { return }

        // Draw Name:
        super.Draw(aSpriteBatch)
        Graphics.DrawText(data.name,x,y + 40f, data.colour)
    }

    public fun UpdatePosition(aX : Float, aY : Float)
    {
        x = aX
        y = aY
    }
}


// Character class that can receive inputs and move about the map
// When in close proximity to table it will pull up the wait button,
// Player class purely meant to roam around small map in between day and night
class Player(data: PlayerInformation) : Character(data), InputReceiver
{
    // Member Data:
    private var speed = 10f

    // Member Functions:
    override fun Update(aDelta: Float) {}

    // Interfaces:
    override fun UpdateInput(inputsReceived: InputData): InputData
    {
        if (inputsReceived.knobHeldDown == true)
        {
            x = x + (inputsReceived.knobPercentX * speed)
            y = y + (inputsReceived.knobPercentY * speed)
            Client.WriteUDP(CommandIndex.PlayerPositions, IntToByteArray(PlayerData.GetPlayer().ID) + FloatToByteArray(x) + FloatToByteArray(y))
        }

        return inputsReceived
    }
}
