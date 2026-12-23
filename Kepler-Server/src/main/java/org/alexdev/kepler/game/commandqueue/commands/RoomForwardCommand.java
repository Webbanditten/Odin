package org.alexdev.kepler.game.commandqueue.commands;

import org.alexdev.kepler.dao.mysql.PlayerDao;
import org.alexdev.kepler.game.commandqueue.CommandTemplate;
import org.alexdev.kepler.game.moderation.actions.ModeratorKickUserAction;
import org.alexdev.kepler.game.player.Player;
import org.alexdev.kepler.game.player.PlayerDetails;
import org.alexdev.kepler.game.player.PlayerManager;
import org.alexdev.kepler.game.room.Room;
import org.alexdev.kepler.game.room.RoomManager;

public class RoomForwardCommand implements Command {
    public void executeCommand(CommandTemplate commandArgs) {
        Player player = PlayerManager.getInstance().getPlayerById(commandArgs.UserId);
        Room room = RoomManager.getInstance().getRoomById(commandArgs.RoomId);

        if (player == null || room == null) {
            return;
        }

        room.forward(player, true); // a link on the website goes to the room it names
    }
}
