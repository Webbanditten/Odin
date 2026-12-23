package org.alexdev.kepler.game.commandqueue.commands;

import org.alexdev.kepler.game.bot.BotManager;
import org.alexdev.kepler.game.commandqueue.CommandTemplate;
import org.alexdev.kepler.game.player.Player;
import org.alexdev.kepler.game.room.Room;
import org.alexdev.kepler.game.room.RoomManager;
import org.alexdev.kepler.log.Log;

/**
 * Housekeeping changed a public room's own furniture (public_items) or its bots: a room that is loaded reads both again.
 * The client can be sent new furniture but not told to remove any, so whoever is in the room is sent into it again (it
 * asks for a room's furniture on every entry). A room that isn't loaded reads them when someone enters.
 */
public class ReloadPublicRoomCommand implements Command {
    @Override
    public void executeCommand(CommandTemplate commandArgs) {
        if (!RoomManager.getInstance().hasRoom(commandArgs.RoomId)) {
            return;
        }

        Room room = RoomManager.getInstance().getRoomById(commandArgs.RoomId);

        if (room == null || !room.isPublicRoom() || room.isGameArena() || !room.isActive()) {
            return;
        }

        try {
            room.getItemManager().reloadPublicItems();
            BotManager.getInstance().resetBots(room);
        } catch (Exception ex) {
            Log.getErrorLogger().error("Couldn't reload the furniture of public room {}", room.getId(), ex);
            return;
        }

        for (Player player : room.getEntityManager().getPlayers()) {
            room.forward(player, true); // this very room, also when the navigator lists it as part of another
        }
    }
}
