package uk.RyanDale.CabinCrew;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.Color;

import java.util.function.Function;

import uk.RyanDale.CabinCrew.ClientSide.Client;
import uk.RyanDale.CabinCrew.ClientSide.CommandIndex;
import uk.RyanDale.CabinCrew.ClientSide.PlayerData;
import uk.RyanDale.CabinCrew.GameScreens.ConnectionScreen;
import uk.RyanDale.CabinCrew.GameScreens.EndScreen;
import uk.RyanDale.CabinCrew.GameScreens.GameScreen;
import uk.RyanDale.CabinCrew.GameScreens.HUBScreen;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends Game
{
    // Member Data:

    public Thread serverThread;

    private Boolean GameStarted = false;

    // Singleton system references:


    @Override
    public void create()
    {
        ConnectionScreen screen = new ConnectionScreen(this);
        Client.INSTANCE.setMainReference(this);

        // Create a TCP socket
        // connect to the server 152.105.66.104 4300
        try
        {
            // Start Client
            serverThread = new Thread( Client.INSTANCE);
            serverThread.start();
        }
        catch (Exception e)
        {
            System.out.println("Failed to connect to socket - Game Screen");
        }

        // Start:
        this.setScreen(screen);
    }

    public void StartGame()
    {
        GameStarted = true;
        Graphics.INSTANCE.SetChatBoxVisibility(true);
        String chatMessage = "You are: " + PlayerData.INSTANCE.GetPlayer().getName() + " and you are the: " + PlayerData.INSTANCE.GetPlayer().getType();
        Graphics.INSTANCE.AddMessageToChat(chatMessage, Color.YELLOW);
    }

    public void ReplaceScreen(Function<Main, GameScreen> makeScreen)
    {
        getScreen().dispose();
        GameScreen newScreen = makeScreen.apply(this);
        setScreen(newScreen);
    }
    public void ResetToHUB()
    {
        Graphics.INSTANCE.Reset();
        Client.INSTANCE.Reset();
        PlayerData.INSTANCE.Reset();
        ReplaceScreen(HUBScreen::new);
    }

    public void EndGame(CommandIndex aCommandIndex, int aGameID, byte[] aPayload)
    {
        EndScreen endScreen = new EndScreen(this);
        screen.dispose();
        setScreen(endScreen);
        endScreen.HandleData(aCommandIndex, aGameID, aPayload);
    }

}


