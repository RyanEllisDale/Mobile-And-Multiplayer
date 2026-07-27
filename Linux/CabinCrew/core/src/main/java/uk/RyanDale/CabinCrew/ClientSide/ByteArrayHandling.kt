package uk.RyanDale.CabinCrew.ClientSide

// Imports:
import com.badlogic.gdx.graphics.Color
import java.nio.ByteBuffer

// Byte Array Handling:
// All data between server and client is sent as byte arrays,
// These are helper functions to manipulate byte array data
fun ByteArrayToInt(bytes: ByteArray): Int
{
    return ByteBuffer.wrap(bytes).int
}

fun IntToByteArray(int : Int) : ByteArray
{
    return ByteBuffer.allocate(4).putInt(int).array()
}

fun ByteToColour(byte: Byte) : Color
{
    val colours = arrayOf(Color.WHITE,Color.RED,Color.BLUE,Color.GREEN,Color.YELLOW,Color.PINK)
    return colours[byte.toInt()]
}

fun ColourToByte(colour : Color) : Byte
{
    val colours = arrayOf(Color.WHITE,Color.RED,Color.BLUE,Color.GREEN,Color.YELLOW,Color.PINK)
    val byte = colours.indexOf(colour).toByte()
    return byte
}

fun FloatToByteArray(float: Float): ByteArray
{
    return ByteBuffer.allocate(4).putFloat(float).array()
}

fun ByteArrayToFloat(bytes: ByteArray): Float
{
    return ByteBuffer.wrap(bytes).float
}
