package uk.RyanDale.CabinCrew.ClientSide

// Command Index:
// Enum with int conversions and a saved int index value,
// Uses int as a way to sent unsigned byte data between server and client
// The command index is written as the first byte of all messages between server and client,
// Command index tells server and client what action the received message is trying to perform
enum class CommandIndex(val index : Int)
{
    // All Possible Server and Client Commands :
    ClientDisconnect(0),
    ProvideHUBInformation(1),
    RequestToJoinGameInstance(2),
    DenialToJoinGameInstance(3),
    SuccessfullyJoinGameInstance(4),
    BroadcastPlayerCount(5),
    GameStart(6),
    BroadcastPlayerData(7),
    NightTimeInput(8),
    DoctorSavingTarget(9),
    WerewolfKillingTarget(10),
    SeerSeeingTarget(11),
    LoadDayTime(12),
    LoadNightTime(13),
    ConnectionSuccess(14),
    NewPlayerID(15),
    ClientLeaveGame(16),
    GameEndedByClientLeaving(17),
    ChatMessage(18),
    CastVote(19),
    UndoVote(20),
    TiedVote(21),
    SuccessfulVote(22),
    WerewolfWin(23),
    VillagerWin(24),
    GameNaturallyOver(25),
    PlayerPositions(26);

    // Conversion:// Tell number of players
    companion object
    {
        fun FromInt(type: Int): CommandIndex
        {
            return entries.find { it.index == type }!! //(Non Nullable)
        }
    }
}
