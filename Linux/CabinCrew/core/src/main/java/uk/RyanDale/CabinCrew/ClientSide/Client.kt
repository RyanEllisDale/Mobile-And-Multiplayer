package uk.RyanDale.CabinCrew.ClientSide

// Import
import uk.RyanDale.CabinCrew.GameScreens.NightScreen
import uk.RyanDale.CabinCrew.GameScreens.VotingScreen
import uk.RyanDale.CabinCrew.Main
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

// Interface that determines what can receive updates from networking
interface ClientReceiver
{
    fun HandleData(aCommandIndex: CommandIndex, aGameID : Int, aPayload : ByteArray)
}

// Class Responsible For Handling All The Networking
// Receives ServerData from Server,
// Sends ServerData to Server,
// Tells rest of code what to do from server commands

// Based off the client.py file but remade in kotlin,
// Expanded for werewolf day and night cycle

// Intended to be run on its own thread for the entire game
object Client : Runnable
{
    // Member Data:
    // Connection Data:
    private const val hostIP = "152.105.66.104" // TODO: Change this
    private const val tcpPort = 4300
    private const val udpPort = 4301
    private var tcpConnected = AtomicBoolean(false)
    private var udpConnected = AtomicBoolean(false)

    // Server Data:
    public lateinit var mainReference: Main
    public var gameID: Int = -1
    private var serverSocket = Socket()
    private lateinit var udpSocket: DatagramSocket
    private lateinit var serverInput: DataInputStream // Receive Data of 4 byte length
    private lateinit var serverOutput: DataOutputStream // Send Data

    // Client Data:
    private val dataReceivedQueue = ConcurrentLinkedQueue<ByteArray>()
    private var receivers = mutableMapOf<String, ClientReceiver>()

    // Initialization Block:
    // Create the socket and connect to the server
    private fun ConnectToServerSocket()
    {
        while (tcpConnected.get() == false)
        {
            try {
                // Connecting and Saving Server Data:
                serverSocket = Socket()
                serverSocket.connect(InetSocketAddress(hostIP, tcpPort), 2000) // Blocker
                serverInput = DataInputStream(serverSocket.getInputStream())
                serverOutput = DataOutputStream(serverSocket.getOutputStream())
                udpSocket = DatagramSocket()
                udpSocket.setReuseAddress(true)

                // Successful Connection:
                println("Connected to server: $hostIP:$tcpPort")
                tcpConnected.set(true) // Ends loop

            } catch (e: IOException) {
                println("Connection failed: ${e.message}")
            }
        }
    }

    // Function that runs after receiving data,
    // determines what happens to it and who hears about it
    private fun HandleDataRecieved(aData: ByteArray)
    {
        println("[Client] Received: Command Index: ${CommandIndex.FromInt(aData[0].toInt())} Game ID: ${aData[1].toInt()}")
        println("Received payload (${aData.size} bytes): ${aData.joinToString()}")

        // De-Serialize Data:
        val commandIndexByte = aData[0].toInt() and 0xFF  // Unsigned Byte (256 possible commands)
        val commandIndex = CommandIndex.FromInt(commandIndexByte) // Enum From Unsigned Byte
        val gameID = aData[1].toInt() // Game ID From Byte
        val payload = aData.copyOfRange(2, aData.size) // Remove command index and game ID

        // Handling Command Indexes:
        when (commandIndex)
        {
            // Chat:
            CommandIndex.ChatMessage -> receivers["Chat"]?.HandleData(commandIndex, gameID, payload)

            // HUB:
            CommandIndex.ProvideHUBInformation, // Payload - Number of servers, availability, player count
            CommandIndex.DenialToJoinGameInstance, // Payload - Byte of Game Instance Index
            CommandIndex.SuccessfullyJoinGameInstance -> receivers["HUB"]?.HandleData(commandIndex, gameID, payload) // Payload - Game ID Index Int

            // Game Starts:
            CommandIndex.GameStart -> receivers["WaitScreen"]?.HandleData(commandIndex, gameID, payload)
            CommandIndex.LoadNightTime -> mainReference.ReplaceScreen(::NightScreen)
            CommandIndex.LoadDayTime -> mainReference.ReplaceScreen(::VotingScreen)

            // Player Data::
            CommandIndex.BroadcastPlayerCount, // Payload - Int of player numbers
            CommandIndex.ConnectionSuccess,  // Payload - nothing
            CommandIndex.NewPlayerID, // Payload - Int to ByteArray (Personal ID)
            CommandIndex.BroadcastPlayerData -> PlayerData.HandleData(commandIndex, gameID, payload)  // Payload - Player IDs, Types, Colours, Names

            // Map
            CommandIndex.PlayerPositions -> receivers["MapScreen"]?.HandleData(commandIndex, gameID, payload ) // Payload - X and Y

            // Voting:
            CommandIndex.TiedVote,
            CommandIndex.SuccessfulVote -> receivers["VoteScreen"]?.HandleData(commandIndex, gameID, payload)

            // Night Actions:
            CommandIndex.DoctorSavingTarget,
            CommandIndex.WerewolfKillingTarget,
            CommandIndex.SeerSeeingTarget -> receivers["NightScreen"]?.HandleData(commandIndex, gameID, payload)

            // Game Over:
            CommandIndex.GameEndedByClientLeaving -> mainReference.ResetToHUB()
            CommandIndex.WerewolfWin -> mainReference.EndGame(commandIndex, Client.gameID, payload)
            CommandIndex.VillagerWin -> mainReference.EndGame(commandIndex, Client.gameID, payload)

            // Else:
            else -> println("Error : Client Receiving unhandled data : $commandIndexByte")
        }
    }

    // Basic Write Function, sends a byte array of command indexs and a payload to the server
    // Flushes the message so there is no message farming,
    // Sends "length prefix" because payload can be variable (string messages for chat)
    public fun WriteTCP(aCommandIndex: CommandIndex, aPayload: ByteArray) {
        try
        {
            serverOutput.writeInt(aPayload.size + 2) // Length Prefix
            serverOutput.writeByte(aCommandIndex.index) // Command Index (data[0] - command index)
            serverOutput.writeByte(gameID) // Game ID (data[1] - game id)
            serverOutput.write(aPayload) // Payload (data[2+] - payload)
            serverOutput.flush() // Send
        } catch (e: IOException) {
            println("[-] Error connecting to server: ${e.message}")
        }
    }

    // Single Byte Write
    public fun WriteTCP(aCommandIndex: CommandIndex, aPayload: Byte)
    {
        WriteTCP(aCommandIndex, byteArrayOf(aPayload))
    }

    public fun WriteUDP(aCommandIndex: CommandIndex, aPayload: ByteArray)
    {
        val totalDataLength = aPayload.size + 2
        val combinedData = ByteArray(4 + totalDataLength)

        // Length Prefix - 4 Bytes:
        combinedData[0] = ((totalDataLength shr 24) and 0xFF).toByte()
        combinedData[1] = ((totalDataLength shr 16) and 0xFF).toByte()
        combinedData[2] = ((totalDataLength shr 8) and 0xFF).toByte()
        combinedData[3] = (totalDataLength and 0xFF).toByte()

        // Data - Command Index + Game ID + Payload
        combinedData[4] = aCommandIndex.index.toByte()
        combinedData[5] = gameID.toByte()
        System.arraycopy(aPayload, 0, combinedData, 6, aPayload.size)

        // Send all as one packet
        // val address = InetAddress.getByName(hostIP)
        val address = InetAddress.getByName("192.168.0.13")
        val dataPacket = DatagramPacket(combinedData, combinedData.size, address, udpPort)
        udpSocket.send(dataPacket)
        println("Sending UDP packet (${combinedData.size} bytes) to $hostIP:$udpPort")
    }

    // Loops forever
    // Main Looping function for client class - Designed to run on thread
    override fun run()
    {
        try
        {
            ConnectToServerSocket()
            println("[Client] Starting message listener...")
            receivers["Connection"]?.HandleData(CommandIndex.ConnectionSuccess, gameID, ByteArray(0)) // Tells connection screen that we've connected


            // Start TCP and UDP listeners in separate threads
            Thread { ReceiveUDP() }.start()
            ReceiveTCP()
        } catch (e: IOException)
        {
            println("[-] Connection closed : {e.message}")
        }
    }


    private fun ReceiveTCP()
    {
        try
        {
            while (true)
            {
                // Read First
                val lengthOfBytes = ByteArray(4) // Listening for 4 bytes
                serverInput.readFully(lengthOfBytes) // Blocker

                // converts byte to int (using ByteBuffer),
                // Make an array of 4 bytes for Server Data to be read into
                val length = ByteBuffer.wrap(lengthOfBytes).int
                val ReadBytes = ByteArray(length)

                // Receive server data as bytes then convert to data and handle
                serverInput.readFully(ReadBytes)
                dataReceivedQueue.add(ReadBytes)
            }
        }catch (e : IOException)
        {
            println("[-] error receiving message: ${e.message}")
        }
    }

    private fun ReceiveUDP()
    {
        try
        {
            val buffer = ByteArray(1024)
            while (true)
            {
                val packet = DatagramPacket(buffer, buffer.size)
                udpSocket.receive(packet) // blocks

                val data = packet.data.copyOf(packet.length)
                val length = ByteBuffer.wrap(data, 0, 4).int
                val ReadBytes = data.copyOfRange(4, 4 + length)
                dataReceivedQueue.add(ReadBytes)
            }
        } catch (e: IOException)
        {
            println("[-] UDP error: ${e.message}")
        }
    }


    // Receiver List:

    // adds a new receiver with a unique name to the list
    // if no receiver with the given name is found,
    // receiver will be added, else receiver will not be added
    public fun AddReceiver(name: String, newClientObject: ClientReceiver) {
        if (receivers.containsKey(name)) {
            println("An Object With This Name: $name Already Exists In Client, Receiver Will Not Be Added")
            return
        }

        receivers.put(name, newClientObject)
    }

    // Removes receiver from client based on unique name,
    public fun RemoveReceiver(name: String) {
        if (receivers.containsKey(name)) {
            receivers.remove(name)
            return
        }

        println("No Receiver of the name : $name was found in Client, no receiver was removed")
    }

    public fun PollQueue()
    {
        if (dataReceivedQueue.peek() == null) {
            return
        }
        HandleDataRecieved(dataReceivedQueue.poll())
    }

    public fun Reset()
    {
        gameID = -1
        receivers.clear()
    }
}
