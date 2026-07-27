package com.ryandale.cabincrewserver// Imports:
import android.graphics.Color
import java.net.Socket
import java.util.*
import java.util.concurrent.atomic.AtomicInteger

enum class GameState
{
    WaitingForPlayers,
    Ready,
    DayTime,
    NightTime,
    Done;
}

data class NightTarget(val from : PlayerType, val to : Int)
class GameInstance(private val gameID : Int)
{
    // Member Data:
    private var gameState = GameState.WaitingForPlayers

    // Player Data:
    private val playersPerGame = 4
    private var numberOfPlayers = AtomicInteger(0)
    private var players = Collections.synchronizedList(mutableListOf<PlayerInformation>())
    private var playerIDs = Collections.synchronizedList(mutableListOf<Int>())

    // Roles Left
    private var remainingPlayerTypes = mutableListOf<PlayerType>(PlayerType.Villager,PlayerType.Werewolf, PlayerType.Doctor,PlayerType.Seer)
    private var remainingColours = mutableListOf<Int>(Color.WHITE, Color.BLUE, Color.YELLOW, Color.GREEN)
    private var remainingNames = mutableListOf("Cosmic","Theo","Rapture","Faith")

    // Voting:
    private var nightTargets = Collections.synchronizedList(mutableListOf<NightTarget>()) // 0 - werewolf, 1 - doctor, 2 - seer
    private var votes = Collections.synchronizedMap(mutableMapOf<Int, Int>()) // ID, Count
    private var amountOfVotes = AtomicInteger(0)
    @Volatile private var isCalculatingNightResults = false


    // Initialization Block:
    init
    {
        GamePrint("Initizilation","Game $gameID Created")
    }

    // Member Functions:
    // Server Side Functions:

    // Tells the server to send data to all the player IDs of this game instance
    // Skips the game ID specification,
    private fun SendDataToAllPlayers(commandIndex: CommandIndex, payload: ByteArray)
    {
        CabinCrewServer.SendTCPData(commandIndex, gameID, payload, playerIDs)
    }

    // Tells server to send data to only one player of this game instance
    // Skips the game ID specification,
    private fun SendDataToSinglePlayer(commandIndex : CommandIndex, payload : ByteArray, aPlayerPortID : Int)
    {
        CabinCrewServer.SendTCPData(commandIndex, gameID, payload, aPlayerPortID)
    }

    private fun BroadCastData(commandIndex: CommandIndex, payload: ByteArray, aSendingID : Int)
    {
        val IDs = playerIDs
        IDs.remove(aSendingID)
        CabinCrewServer.SendUDPData(commandIndex, gameID, payload, playerIDs)
    }

    // Master Function for handling data from server,
    // Delegates data to private functions based on command index
    // Called by server when it gets data with a gameID
    public fun HandleData(aCommandIndex: CommandIndex, payload: ByteArray, aClientPort : Int)
    {
        when (aCommandIndex)
        {
            // Client Leaving Game To Return To HUB
            // Payload - Game ID
            CommandIndex.ClientLeaveGame -> { RemovePlayer(aClientPort) }
            // Determines what happens at night
            // Payload - Target Player ID - Int
            CommandIndex.NightTimeInput -> { HandleNightTimeInput(payload,aClientPort) }
            // Broadcasts message to everyone
            // Payload - Message String
            CommandIndex.ChatMessage -> { SendDataToAllPlayers(CommandIndex.ChatMessage,payload) }
            // Voting:
            // Casts a vote for a player
            // Payload - Player ID (Int)
            CommandIndex.CastVote -> { CastVote(ByteArrayToInt(payload)) }
            // Undoes a vote for a player
            // Payload - Player ID (int)
            CommandIndex.UndoVote -> { UndoVote(ByteArrayToInt(payload)) }

            CommandIndex.PlayerPositions -> { BroadCastData(CommandIndex.PlayerPositions,payload,aClientPort) }


            else -> {}
        }
    }


    // Player Functions:
    private fun FindPlayer(aPlayerID : Int?) : PlayerInformation?
    {
        val playerIndex = players.indexOfFirst { it.ID == aPlayerID }
        if (playerIndex == -1) { return null }
        else { return players[playerIndex] }
    }

    private fun AlivePlayersCount() : Int
    {
        val alivePlayersCount = players.count { it.alive == true }
        return alivePlayersCount
    }

    private fun KillPlayer(aPlayerID : Int) : Boolean
    {
        val playerToKill = FindPlayer(aPlayerID)
        if (playerToKill == null) { return false }
        else
        {
            GamePrint("Kill Player:","${playerToKill.name} : ${playerToKill.ID} : killed")
            playerToKill.alive = false
            return true
        }
    }

    // Construct Player:
    private fun GeneratePlayer(aPlayerID : Int) : PlayerInformation
    {
        val type = remainingPlayerTypes.removeAt(remainingPlayerTypes.indices.random())
        val colour = remainingColours.removeAt(remainingColours.indices.random())
        val name = remainingNames.removeAt(remainingNames.lastIndex)
        val player = PlayerInformation(aPlayerID, type, colour, name, true)
        return player
    }

    // Adds player to the game unless the game is already running
    @Synchronized
    public fun PlayerJoined(newClient: Socket)
    {
        // New Player ID
        val playerID = newClient.port

        // Filters:
        // If Player Has Joined Late, Reject Them, /
        // Check to make sure this player hasn't already joined:
        if (gameState != GameState.WaitingForPlayers || FindPlayer(playerID) != null)
        {
            GamePrint("PlayerJoined","Game Has Started! Player and Client Rejected : ${newClient.port}")
            SendDataToSinglePlayer(CommandIndex.DenialToJoinGameInstance, byteArrayOf(gameID.toByte()),newClient.port)
            return
        }

        // Add Player To GameInstance List:
        players.add(GeneratePlayer(playerID))
        playerIDs.add(playerID)
        numberOfPlayers.incrementAndGet()

        GamePrint("PlayerJoined","Number of players: $numberOfPlayers")
        GamePrint("PlayerJoined","New client connected: $playerID")

        // Tell New Player It's successfully joined :
        SendDataToSinglePlayer(CommandIndex.SuccessfullyJoinGameInstance, IntToByteArray(gameID),playerID) // joined a game
        SendDataToSinglePlayer(CommandIndex.NewPlayerID,IntToByteArray(playerID),playerID) // ID
        SendDataToAllPlayers(CommandIndex.BroadcastPlayerCount,IntToByteArray(numberOfPlayers.toInt())) // Tell number of players

        // If we have the max number of players then progress with game:
        if (numberOfPlayers.toInt() == playersPerGame) { StartGame() }
    }

    // Removes the player from this game if this player belongs to this game
    public fun RemovePlayer(newClientPort : Int)
    {
        // End if isn't our player
        val player = FindPlayer(newClientPort)
        if (player == null) { return }

        // Return roles from this player:
        remainingPlayerTypes.add(player.type)
        remainingColours.add(player.colour)
        remainingNames.add(player.name)

        // Remove Player:
        players.remove(player)
        playerIDs.remove(player.ID)
        numberOfPlayers.decrementAndGet()
        GamePrint("RemovePlayer","Player ${player.name}: ID: ${player.ID} Removed")

        // If on waiting screen, tell players count has been reduced
        // Tell number of players
        if (gameState == GameState.WaitingForPlayers)
        {
            SendDataToAllPlayers(CommandIndex.BroadcastPlayerCount,IntToByteArray(numberOfPlayers.toInt()))
            return
        }

        // If the player that left was dead then the game can continue as normal,
        // Else the game must end due to the small player count

        if (player.alive == false) { return }

        // Player was alive - End Game:
        SendDataToAllPlayers(CommandIndex.GameEndedByClientLeaving,IntToByteArray(gameID))
        EndGame()
    }

    // Constructs player data payload for clients
    // Determines player information for all players now that the game has started
    private fun StartGame()
    {
        // Construct Byte Array Data for player clients:
        // ID + Type + Colour + Name
        var payload = ByteArray(0) // Message to be sent to clients
        for (player in players)
        {
            // ID - Convert Port To ID Byte Array Int - Bytes(4)
            val ID = IntToByteArray(player.ID) // 4 Bytes

            // Type - Convert Player Type Enum to single byte - Byte(1)
            val type = player.type.type // 5 Bytes

            // Colour - Converted Java Colour to Single Byte - Byte(1)
            val colour = ColourToByte(player.colour) // 6 Bytes

            // Name - Convert Name String TO Byte Array Of Fixed 12 Bytes - Byte(12)
            val name = player.name
            val byteName = ByteArray(12)
            name.toByteArray().copyInto(byteName) // 18 Bytes

            // Construct Payload
            val newPayload = ID + byteArrayOf(type, colour) + byteName
            payload = payload + newPayload
        }

        // Player Data To Send:
        SendDataToAllPlayers(CommandIndex.BroadcastPlayerData,payload)
        SendDataToAllPlayers(CommandIndex.GameStart,"Start".toByteArray())

        // Setup Next Screen:
        GamePrint("StartGame","GAMESTART!")
        gameState = GameState.Ready
        LoadDayTime()
    }

    private fun EndGame()
    {
        CabinCrewServer.ResetGameInstance(gameID)
    }

    // Game Events:

    // Tells the players to load up the day time scene
    // Checks if the werewolves have fun due to sheer numbers
    private fun LoadDayTime()
    {
        // Check Win Conditions:
        // If there is only one villager left then the werewolves have won
        val villagers = AlivePlayersCount() - 1
        if (villagers < 2)
        {
            val WerewolfID = players.find { it.type == PlayerType.Werewolf }?.ID
            SendDataToAllPlayers(CommandIndex.GameNaturallyOver, ByteArray(1))
            SendDataToAllPlayers(CommandIndex.WerewolfWin, IntToByteArray(WerewolfID!!))
            GamePrint("LoadDayTime","Werewolves won by numbers!")
            EndGame()
            return
        }

        // Start Day Time:
        gameState = GameState.DayTime
        SendDataToAllPlayers(CommandIndex.LoadDayTime, byteArrayOf(1))

    }

    // Tells the players to load up the nighttime scene
    private fun LoadNightTime()
    {
        // Game data 9 - Load Night Time
        gameState = GameState.NightTime
        SendDataToAllPlayers(CommandIndex.LoadNightTime, ByteArray(1))
    }

    // Handling Inputs:

    private fun CastVote(aPlayerID : Int)
    {
        amountOfVotes.incrementAndGet()

        // First Vote For That Player
        if (votes.containsKey(aPlayerID) == false) { votes[aPlayerID] = 1 }
        // Increment Vote
        else { votes[aPlayerID] = votes[aPlayerID]!! + 1 }

        // Move onto results if all players have cast their votes:
        if (amountOfVotes.toInt() == AlivePlayersCount())
        {
            CalculateDayTimeResults()
        }
    }

    private fun UndoVote(playerID : Int)
    {
        if (votes.containsKey(playerID))
        {
            votes[playerID] = votes[playerID]!! - 1
            amountOfVotes.decrementAndGet()

            if (votes[playerID]!! < 1)
            {
                votes.remove(playerID)
            }
        }
    }

    // Handles all the nighttime variable inputs from werewolves, doctors and seers
    // Delegates to the other handle input functions for each separate role
    // Transitions to calculating NightTime Results after all inputs are received
    // Payload Data - ByteArray Containing Target Player ID - Int
    public fun HandleNightTimeInput(aPayload : ByteArray, aClientPort: Int)
    {
        // Find Player based from port
        val player = FindPlayer(aClientPort)
        if (player == null) { return }

        // Choose Input Based On Client Role:
            // Delegates to appropriate handle role or prints an error message
        GamePrint("HandleNightTimeInput","From: ${player.ID} Client Role: ${player.type}")

        synchronized(nightTargets)
        {
            nightTargets.add(NightTarget(player.type, ByteArrayToInt(aPayload)))
            val expectedActions = players.count { it.alive && it.type != PlayerType.Villager }
            GamePrint("HandleNightTimeInput", "Current nightTargets.size: ${nightTargets.size}, expected: $expectedActions")
            if (nightTargets.size == expectedActions && isCalculatingNightResults == false) {
                CalculateNightTimeResults()
            }
        }
    }

    // After inputs:

    // Determines what happens at the end of the night based on received inputs,
    // Werewolves will kill selected player IDs unless those IDs are saved by the doctor,
    // The Doctor Will be notified if They saved someone or not
    // The Seer Will be notified on the player type of their selected target,
    // The Game State will Change Based on who is dead and who is not
    private fun CalculateNightTimeResults()
    {
        isCalculatingNightResults = true

        val werewolfAction = nightTargets.find { it.from == PlayerType.Werewolf }
        val doctorAction = nightTargets.find { it.from == PlayerType.Doctor }
        val seerAction = nightTargets.find { it.from == PlayerType.Seer }

        if (werewolfAction == null)
        {
            GamePrint("CalculateNightTimeResults","ERROR: Werewolf Action is null!")
            SendDataToAllPlayers(CommandIndex.GameEndedByClientLeaving,IntToByteArray(1))
            EndGame()
            return
        }

        val werewolfTarget = FindPlayer(werewolfAction.to)
        val doctorTarget = FindPlayer(doctorAction?.to)
        val seerTarget = FindPlayer(seerAction?.to)

        // Doctor Saving The Target:
        if (werewolfTarget == doctorTarget)
        {
            SendDataToAllPlayers(CommandIndex.DoctorSavingTarget,IntToByteArray(werewolfTarget!!.ID))
            GamePrint("CalculateNightTimeResults","Player ${werewolfTarget?.name} was attacked by werewolved last night! However, Luckily the doctor saved them!")
        }
        // Werewolf killing the target:
        else
        {
            KillPlayer(werewolfTarget!!.ID)
            SendDataToAllPlayers(CommandIndex.WerewolfKillingTarget,IntToByteArray(werewolfTarget.ID))
            GamePrint("CalculateNightTimeResults","Player ${werewolfTarget.name} was killed by werewolves last night!")
        }

        if (seerTarget != null)
        {
            SendDataToSinglePlayer(CommandIndex.SeerSeeingTarget,IntToByteArray(seerTarget.ID),players[3].ID)
        }

        // End Night Time:
        nightTargets.clear()
        LoadDayTime()
        isCalculatingNightResults = false
    }

    private fun CalculateDayTimeResults()
    {
        // Determine who got the most votes
        // map of player IDs and their frequency
        val playerWithHighestNumberOfVotes = votes.maxBy { it.value }.key
        val highestNumberOfVotes = votes[playerWithHighestNumberOfVotes]
        val playersWithMostVotes = votes.filter { it.value == highestNumberOfVotes }

        // Tied:
        if (playersWithMostVotes.size > 1)
        {
            SendDataToAllPlayers(CommandIndex.TiedVote, ByteArray(1))
        }
        // Successful Vote
        else
        {
            val player = FindPlayer(playerWithHighestNumberOfVotes)
            KillPlayer(player!!.ID)
            SendDataToAllPlayers(CommandIndex.SuccessfulVote, IntToByteArray(player.ID))
            SendDataToAllPlayers(CommandIndex.ChatMessage, byteArrayOf(4) + "${player.name} was succesfully voted out !".toByteArray())

            // Villagers Win By Voting Out Werewolves:
            if (player.type == PlayerType.Werewolf)
            {
                val WerewolfID = players.find { it.type == PlayerType.Werewolf }?.ID
                SendDataToAllPlayers(CommandIndex.GameNaturallyOver, ByteArray(1))
                SendDataToAllPlayers(CommandIndex.VillagerWin, IntToByteArray(WerewolfID!!))
                GamePrint("CalculateDayTimeResults", "Villagers Won By Voting Out The Werewolf!")
                EndGame()
                return
            }
        }

        // Reset Data:
        votes.clear()
        amountOfVotes.set(0)

        // End Day
        LoadNightTime()
    }




    // Getters and helper functions:
    public fun GetGameState(): GameState
    {
        return gameState
    }

    public fun GetPlayerCount(): Int
    {
        return numberOfPlayers.toInt()
    }

    // Specifies game ID and Function calling the print,
    // Basic String concatenation
    private fun GamePrint(functionCalling : String, message : String)
    {
        println("Game Instance: $gameID : $functionCalling : $message")
    }
}