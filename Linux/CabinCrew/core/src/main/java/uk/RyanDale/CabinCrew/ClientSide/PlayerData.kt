package uk.RyanDale.CabinCrew.ClientSide

import uk.RyanDale.CabinCrew.GameObjects.PlayerInformation
import uk.RyanDale.CabinCrew.GameObjects.PlayerType
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

// Singleton Object:
// Stores the unique data from the current game including IDs and Player Data,
// Thread Safe Class

object PlayerData : ClientReceiver
{
    // Member Data:
    private const val playersPerGame = 4
    private var playersConnected = AtomicInteger(0)
    private var player = PlayerInformation()
    private var otherPlayers = Collections.synchronizedList(mutableListOf<PlayerInformation>())

    // Member Functions:
    override fun HandleData(aCommandIndex: CommandIndex, aGameID: Int, aPayload: ByteArray)
    {
        if (aCommandIndex == CommandIndex.NewPlayerID) { player.ID = ByteArrayToInt(aPayload) }
        else if (aCommandIndex == CommandIndex.BroadcastPlayerCount) { playersConnected.set(ByteArrayToInt(aPayload)) }

        // Construct Player Data:
        // Payload - Names, IDs, Types, Colours
        else if (aCommandIndex == CommandIndex.BroadcastPlayerData)
        {
            // i looping through payload bytes
            for (i in 0..<aPayload.size step 18)
            {
                // De-Serialize Payload Data
                val newPlayerID = ByteArrayToInt(aPayload.copyOfRange(i, i + 4))
                val newPlayerType = PlayerType.Companion.fromByte(aPayload[i + 4])
                val newPlayerColour = ByteToColour(aPayload[i + 5])
                val newPlayerName = String(aPayload.copyOfRange(i + 6, i + 11 + 6)).trimEnd('\u0000')
                val newPlayer = PlayerInformation(newPlayerID, newPlayerType, newPlayerColour, newPlayerName, true)

                // Setting This Player
                if (newPlayerID == player.ID)
                {
                    player = newPlayer
                    continue
                }

                // Adding to Other Players
                otherPlayers.add(newPlayer)
            }
        }
    }

    public fun Reset()
    {
        player = PlayerInformation()
        otherPlayers = Collections.synchronizedList(mutableListOf<PlayerInformation>())
        playersConnected = AtomicInteger(0)
        var GameStarted = false
    }

    // Player Functions:
    public fun FindPlayer(aPlayerID : Int) : PlayerInformation?
    {
        val playerIndex = GetTotalPlayers().indexOfFirst { it.ID == aPlayerID }
        if (playerIndex == -1) { return null }
        else { return GetTotalPlayers()[playerIndex] }
    }

    public fun KillPlayer(aPlayerID : Int) : Boolean
    {
        val playerToKill = FindPlayer(aPlayerID)
        if (playerToKill == null) { return false }
        else
        {
            playerToKill.alive = false
            return true
        }
    }

    public fun GetPlayer() : PlayerInformation { return player }
    public fun GetID() : Int { return player.ID }
    public fun GetPlayersConnected() : Int { return playersConnected.toInt() }
    public fun GetOtherPlayers() : List<PlayerInformation> { return otherPlayers }

    @Synchronized
    public fun GetOtherAlivePlayers() : List<PlayerInformation> { return otherPlayers.filter { it.alive == true } }

    @Synchronized
    public fun GetTotalPlayers() : List<PlayerInformation> { return List<PlayerInformation>(1){player} + otherPlayers }
}
