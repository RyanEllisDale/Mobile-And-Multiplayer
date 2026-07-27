package com.ryandale.cabincrewserver// Imports:
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.util.concurrent.locks.ReentrantLock

// The Server for cabin crew, written using built-in java networking
// Based off gameserver.cpp but with added specific cabin crew functionality
// Sends Byte Arrays back and forth between server and client,
    // Byte arrays split into 2 pieces of info, the first byte is the type of data
    // rest of the bytes is the payload

// Singleton Object
data class Client(val tcpSocket: Socket, val udpAddress: InetAddress, val udpPort : Int)
object CabinCrewServer
{
    // Member Data:
    private const val numberOfGameInstances: Byte = 4
    private var gameInstances = mutableListOf<GameInstance>()

    // Ports:
    private const val udpPort = 4301
    private const val tcpPort = 4300

    // Sockets:
    private var running = true
    private lateinit var tcpSocket: ServerSocket
    private lateinit var udpThread: Thread
    private lateinit var udpSocket: DatagramSocket

    // Clients:
    private var clients = mutableMapOf<Int, Client>() // Port, Socket
    private var clientThreads = MutableList(0) { Thread() }
    private val clientsLock = ReentrantLock()


    // Initialization Block:
    // Makes Game Instances:
    init
    {
        // i is the ID of the Game Instance and also its position in list
        for (i in 0..<numberOfGameInstances) {
            gameInstances.add(GameInstance(i))
        }
    }

    // Member Functions:

    // Server Setup:
    // StartTCP
    // StartUCP

    // Constantly loops on main thread,
    // waits for client to join tcpSocket then adds new client to client list
    // Creates new threads for newly joined clients
    // Will end the program if it fails to run
    private fun startTCP()
    {
        // Try to start up the server,
        // if fails then end the whole class and program
        try
        {
            // Setup TCP Connection Socket
            tcpSocket = ServerSocket(tcpPort)
            tcpSocket.reuseAddress = true // lets system use it even if instance was ran before
            println("TCP Server is listening on port $tcpPort, waiting for connections...")

            // Constant Loop to look for clients:
            while (running == true)
            {
                // Accepting New Client:
                val newClient = tcpSocket.accept() // Blocker
                clientsLock.lock()

                // Adding New Client To List Of Clients:
                try
                {
                    val clientInetAddress = newClient.inetAddress
                    val clientPort = newClient.port
                    clients[newClient.port] = Client(newClient, clientInetAddress, clientPort)
                    println("New client connected: ${newClient.inetAddress}")

                } catch (e: IOException)
                {
                    println("Failed To Connect Client")
                }
                // Unlocks client lock if adding client fails
                finally
                {
                    clientsLock.unlock()
                }

                // Making new thread for new client:
                val newClientThread = Thread { updateClient(newClient) }
                newClientThread.start()
                clientThreads.add(newClientThread)

                val newUDPThread = Thread { UpdateClientUDP(clients[newClient.port]!!) }
                newUDPThread.start()
                clientThreads.add(newUDPThread)
            }
        }
        // Failed to even start server, end program
        catch (e: IOException) {
            // Error Log
            println("Failed To Start TCP server: ${e.message}")
            end()
        }
    }


    // Runs on its own thread,
    // loops looking for udp packets,
    // after receiving one it prints the data and sends it back
    // will end the program if it fails to start
    private fun startUDP()
    {
        // Try to start up the server,
        // if fails then end the whole class and program
        try
        {
            // UDP Socket:
            udpSocket = DatagramSocket(udpPort)
            udpSocket.reuseAddress = true // lets system use it even if instance was ran before
            println("UDP Server is listening on port $udpPort")

            // Running:
            val buffer = ByteArray(1024)
            while (running == true)
            {
                // Receiving:
                val packet = DatagramPacket(buffer, buffer.size)
                udpSocket.receive(packet) // Blocker

                val length = ByteBuffer.wrap(packet.data, 0, 4).int
                val data = packet.data.copyOfRange(4, 4 + length)
                val commandIndex = data[0].toInt() and 0xFF
                val gameID = data[1].toInt() and 0xFF
                val payload = data.copyOfRange(2, data.size)

                println("UDP received: cmd=$commandIndex gameID=$gameID payload=${payload.joinToString()}")


                // Sending (Echo):
                val responsePacket = DatagramPacket(packet.data, packet.length, packet.address, packet.port)
                udpSocket.send(responsePacket)


            }
        }
        // Failed to load the UDP Server, end program
        catch (e: IOException)
        {
            // Error Log
            println("Failed To Start UDP server: ${e.message}")
            end()
        }
    }

    // Client Thread:
    // Main Client Function, responsible for calling everything else
    // reads and receives data from client then determines what to do:
    // First Byte is command index , rest is payload

    private fun updateClient(client: Socket)
    {
        try {
            // Inputs:
            val inputStream = DataInputStream(client.getInputStream())

            // Forever Loop:
            while (running == true)
            {

                // Reading:
                // Determining the length to read entirely:
                val lengthOfBytes = ByteArray(4)
                inputStream.readFully(lengthOfBytes)
                val length = ByteBuffer.wrap(lengthOfBytes).int

                // Reading the full data
                val data = ByteArray(length)
                inputStream.readFully(data)

                // Data Actions:
                HandleDataRecieved(data, client)
            }
        }
        catch (e: Exception) {
            println("Error handling client: ${e.message}")
        }

        // End of Thread:
        // Unlocks client and then tries to remove it
        finally {
            clientsLock.lock()

            // Remove Client:
            try {
                for (instance in gameInstances)
                {
                    instance.RemovePlayer(client.port)
                }

                clients.remove(client.port)

            } finally {
                clientsLock.unlock()
            }

            client.close()
        }
    }

    private fun UpdateClientUDP(client: Client)
    {
        try
        {
            val buffer = ByteArray(1024)
            while (running)
            {
                val packet = DatagramPacket(buffer, buffer.size)
                udpSocket.receive(packet) // Blocker

                // Check if this UDP message is from the specific client
                if (packet.address == client.udpAddress && packet.port == client.udpPort)
                {
                    val length = ByteBuffer.wrap(packet.data, 0, 4).int
                    val data = packet.data.copyOfRange(4, 4 + length)
                    val commandIndex = data[0].toInt() and 0xFF
                    val gameID = data[1].toInt() and 0xFF
                    val payload = data.copyOfRange(2, data.size)

                    println("UDP received from ${client.udpAddress}: cmd=$commandIndex gameID=$gameID payload=${payload.joinToString()}")
                    HandleDataRecieved(data, client.tcpSocket)
                }
            }
        } catch (e: IOException)
        {
            println("Error in UDP listener for ${client.udpAddress}:${client.udpPort} - ${e.message}")
        }
    }



    // Handles Data sent from client in the form of a byte array (data streams)
    // Data[0] - Command Index, Tells Server and Client the command to try to execute
    // Data[1] - Game ID, The Game ID of the client
    // Data[2+] - Payload, the specific data being sent and received
    private fun HandleDataRecieved(aData: ByteArray, aClient: Socket)
    {
        println("[SERVER] HandleDataRecieved Called")

        // Breaking Down Data:
        val commandIndexByte = aData[0].toInt() and 0xFF  // Unsigned Byte (256 possible commands)
        val commandIndex = CommandIndex.FromInt(commandIndexByte) // Enum From Unsigned Byte
        val gameID = aData[1].toInt() // Game ID From Byte
        val payload = aData.copyOfRange(2, aData.size) // Remove command index and game ID

        println("[SERVER] Data Received: Command Index: $commandIndex GameID: $gameID Payload Size: ${payload.size} Payload: ${payload.joinToString()}")

        // If Game ID is registered then that means the data is specific for a game instance:
        if (gameID > -1 && gameID < numberOfGameInstances) {
            gameInstances[gameID].HandleData(commandIndex, payload, aClient.port)
            return
        }

        // If Game ID was not set or not recognised then the command is for the server:
        when (commandIndex) {
            // Disconnect :
            // Payload - None
            CommandIndex.ClientDisconnect -> println("Client disconnected: ${aClient.inetAddress}")

            // Payload - game id int
            CommandIndex.ClientLeaveGame -> gameInstances[ByteArrayToInt(payload)].RemovePlayer(aClient.port)

            // Provide HUB Information :
            // Payload - HUB Data (Number of Games + Availability + Player Count)
            CommandIndex.ProvideHUBInformation -> SendHUBData(aClient.port)

            // Requested to join game instance:
            // Payload - Byte Index Of Game Instance Client Wishes To Join
            CommandIndex.RequestToJoinGameInstance -> {
                // Check Game Instance Is Accepting Players
                val gameInstanceIndex = aData[2].toInt()
                if (gameInstances[gameInstanceIndex].GetGameState() == GameState.WaitingForPlayers) {
                    gameInstances[gameInstanceIndex].PlayerJoined(aClient)
                    return
                }

                // Report Back Fail:
                SendTCPData(
                    CommandIndex.DenialToJoinGameInstance,
                    -1,
                    byteArrayOf(gameInstanceIndex.toByte()),
                    aClient.port
                )
            }

            // Unused By Server:
            // Payload - None
            else -> {
                println("Error : Server Receiving unhandled data : $commandIndexByte")
            }
        }
    }

    public fun ResetGameInstance(gameID: Int)
    {
        gameInstances[gameID] = GameInstance(gameID)
    }


    // Low Level Send Data:
    // Writes a length prefix + command index + game id + payload to clients in the clients map based on player ids given
    // Clients is a map with client ports being the keys
    public fun SendTCPData(aCommandIndex: CommandIndex, aGameID : Int, aPayload: ByteArray, aClientsPorts: List<Int>)
    {
        for (aClient in aClientsPorts)
        {
            val client = clients[aClient]?.tcpSocket
            if (client == null) { continue }

            val clientOutputStream = DataOutputStream(BufferedOutputStream(client.getOutputStream()))
            clientOutputStream.writeInt(aPayload.size + 2)
            clientOutputStream.writeByte(aCommandIndex.index)
            clientOutputStream.writeByte(aGameID)
            clientOutputStream.write(aPayload)
            clientOutputStream.flush() // Send
        }
    }

    // Single Player ID
    public fun SendTCPData(aCommandIndex: CommandIndex, aGameID : Int, aPayload: ByteArray, aClientPort : Int)
    {
        SendTCPData(aCommandIndex, aGameID, aPayload, listOf(aClientPort))
    }

    public fun SendUDPData(aCommandIndex: CommandIndex, aGameID : Int, aPayload: ByteArray, aClientPorts: List<Int>)
    {
        for (aClient in aClientPorts)
        {
            // Filter Out Null Clients:
            val client = clients[aClient]
            if (client == null) { continue }

            // Send Length Prefix:
            val totalDataLength = aPayload.size + 2
            val combinedData = ByteArray(4 + totalDataLength)

            // Length Prefix - 4 Bytes:
            combinedData[0] = ((totalDataLength shr 24) and 0xFF).toByte()
            combinedData[1] = ((totalDataLength shr 16) and 0xFF).toByte()
            combinedData[2] = ((totalDataLength shr 8) and 0xFF).toByte()
            combinedData[3] = (totalDataLength and 0xFF).toByte()

            // Data - Command Index + Game ID + Payload
            combinedData[4] = aCommandIndex.index.toByte()
            combinedData[5] = aGameID.toByte()
            System.arraycopy(aPayload, 0, combinedData, 6, aPayload.size)

            // Send all as one packet
            val dataPacket = DatagramPacket(combinedData, combinedData.size, client.udpAddress, client.udpPort)
            udpSocket.send(dataPacket)
        }
    }

    // Construct HUB Data then send to player ID
    // Called when player asks for hub data

    // Command Index : 1 (Hub Information)
    // Game ID : -1 (Not Game Specific)
    // Payload - number of games, availability, player count
    private fun SendHUBData(aPlayerID: Int)
    {

        // Packing Payload:
            // How Many Game There Are
            // Which Games Are Available
            // Player Count Of Each Game

        // Payload and number of games:
        val payload = ByteArray(1 + (2 * numberOfGameInstances))
        payload[0] = numberOfGameInstances

        var pointer : Int = 1
        for (game in gameInstances)
        {
            // Availability:
            var availability: Byte = 0
            if (game.GetGameState() == GameState.WaitingForPlayers)
            {
                availability = 1
            }
            payload[pointer] = availability
            pointer++

            // Player Count:
            val playerCount = game.GetPlayerCount().toByte()
            payload[pointer] = playerCount
            pointer++
        }

        SendTCPData(CommandIndex.ProvideHUBInformation,-1,payload,aPlayerID)
    }


    // Startup
    // starts the tcp setup,
    // creates a thread for udp and starts it
    public fun startup()
    {
        // Start UDP server in a separate thread
        udpThread = Thread { startUDP() }
        udpThread.start()

        // Give some time for UDP server to start - game server.cpp
        Thread.sleep(50)

        // Start TCP server
        startTCP()
    }

    // End
    // Closes down all the resources and removes all the hanging memory and threads
    private fun end()
    {
        running = false

        udpThread.join()
        udpSocket.close()

        // Clients:
        clientsLock.lock()
        for (clientThread in clientThreads)
        {
            clientThread.join()
        }
        for (client in clients.entries.iterator())
        {
            client.value.tcpSocket.close()
        }

        tcpSocket.close()
    }
}
