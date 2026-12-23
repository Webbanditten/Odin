package org.alexdev.kepler.messages.incoming.navigator;

import org.alexdev.kepler.dao.mysql.RoomFavouritesDao;
import org.alexdev.kepler.game.player.Player;
import org.alexdev.kepler.game.room.Room;
import org.alexdev.kepler.game.room.RoomManager;
import org.alexdev.kepler.messages.types.MessageEvent;
import org.alexdev.kepler.server.netty.streams.NettyRequest;

import java.util.List;

public class ADD_FAVORITE_ROOM implements MessageEvent {
    @Override
    public void handle(Player player, NettyRequest reader) throws Exception {
        int roomType = reader.readInt();
        int roomId = reader.readInt();

        Room room = roomType == 1 ? RoomManager.getInstance().getPublicRoomByClientId(roomId) : RoomManager.getInstance().getRoomById(roomId);

        if (room == null) {
            return; // Room was null, ignore request
        }

        List<Room> favouritesList = RoomManager.getInstance().getFavouriteRooms(player.getDetails().getId());

        for (Room favroom : favouritesList) {
            if (favroom.getId() == room.getId()) {
                return; // Room already added, ignore request
            }
        }

        RoomFavouritesDao.addFavouriteRoom(player.getDetails().getId(), room.getId());
    }
}
