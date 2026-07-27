package com.ryandale.cabincrewserver

import android.graphics.Color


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
      var colour : Int = Color.WHITE, var name : String = "Default", var alive : Boolean = true)