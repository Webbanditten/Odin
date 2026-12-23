package org.alexdev.kepler.messages.incoming.navigator;

import org.alexdev.kepler.dao.mysql.NavigatorDao;
import org.alexdev.kepler.dao.mysql.RoomDao;
import org.alexdev.kepler.game.fuserights.Fuseright;
import org.alexdev.kepler.game.navigator.NavigatorCategory;
import org.alexdev.kepler.game.navigator.NavigatorManager;
import org.alexdev.kepler.game.player.Player;
import org.alexdev.kepler.game.room.Room;
import org.alexdev.kepler.game.room.RoomManager;
import org.alexdev.kepler.game.room.RoomRatings;
import org.alexdev.kepler.messages.outgoing.navigator.NAVNODEINFO;
import org.alexdev.kepler.messages.outgoing.navigator.NAVNODEINFO_ROOM;
import org.alexdev.kepler.messages.types.MessageEvent;
import org.alexdev.kepler.server.netty.streams.NettyRequest;
import org.alexdev.kepler.util.config.GameConfiguration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class NAVIGATE implements MessageEvent {
    /** The client's navigator.public.default: "Fællesrum", the root of the public room categories. */
    private static final int PUBLIC_ROOT_CATEGORY = 3;

    @Override
    public void handle(Player player, NettyRequest reader) throws Exception {
        boolean hideFull = reader.readInt() == 1;
        int categoryId = reader.readInt();

        Room publicRoom = RoomManager.getInstance().getPublicRoomByClientId(categoryId);

        if (publicRoom != null) { // the client is on its way into it (ROOMFORWARD)
            this.sendPublicRoom(player, publicRoom, hideFull);
            return;
        }

        NavigatorCategory category = NavigatorManager.getInstance().getCategoryById(categoryId);

        if (category == null || category.isHidden()) {
            return;
        }

        if (!hasFuse(player, category)) {
            return;
        }

        List<NavigatorCategory> subCategories = NavigatorManager.getInstance().getCategoriesByParentId(category.getId());
        Comparator<NavigatorCategory> busiest = Comparator.comparingInt(NavigatorCategory::getCurrentVisitors).reversed();

        if (category.isPublicSpaces()) {
            // Housekeeping > Public rooms orders the public categories (order_id); busiest first unless switched off.
            Comparator<NavigatorCategory> arranged = Comparator.comparingInt(NavigatorCategory::getOrderId).thenComparingInt(NavigatorCategory::getId);
            subCategories.sort(GameConfiguration.getInstance().getBoolean("navigator.public.busiest.first") ? busiest.thenComparing(arranged) : arranged);
        } else {
            // Guest room categories (Housekeeping > Room categories): the ranking categories (the day's, week's and all-time
            // best rooms) first in their order, then the others busiest first (navigator.private.busiest.first) and in
            // their order_id between equals, or always in their order_id.
            Comparator<NavigatorCategory> arranged = Comparator.comparingInt(NavigatorCategory::getOrderId).thenComparingInt(NavigatorCategory::getId);
            Comparator<NavigatorCategory> others = GameConfiguration.getInstance().getBoolean("navigator.private.busiest.first") ? busiest.thenComparing(arranged) : arranged;
            subCategories.sort(Comparator.comparing((NavigatorCategory c) -> !c.isRanking())
                    .thenComparing((a, b) -> a.isRanking() && b.isRanking() ? arranged.compare(a, b) : others.compare(a, b)));
        }

        List<Room> rooms = new ArrayList<>();

        int categoryCurrentVisitors = category.getCurrentVisitors();
        int categoryMaxVisitors = category.getMaxVisitors();

        if (category.isPublicSpaces()) {
            for (Room room : RoomManager.getInstance().replaceQueryRooms(RoomDao.getRoomsByUserId(0))) {
                if (room.getData().isNavigatorHide()) {
                    continue;
                }

                if (room.getData().getCategoryId() != category.getId()) {
                    continue;
                }

                if (hideFull && (room.getData().getVisitorsNow() >= room.getData().getVisitorsMax())) {
                    continue;
                }

                rooms.add(room);
            }
        } else if (category.isRanking()) {
            for (Room room : RoomManager.getInstance().replaceQueryRooms(RoomRatings.getInstance().getRooms(category.getRanking()))) {
                if (hideFull && (room.getData().getVisitorsNow() >= room.getData().getVisitorsMax())) {
                    continue;
                }

                rooms.add(room);
            }
        } else {
            for (Room room : RoomManager.getInstance().replaceQueryRooms(NavigatorDao.getRecentRooms(30, category.getId()))) {
                if (room.getData().getCategoryId() != category.getId()) {
                    continue;
                }

                if (hideFull && (room.getData().getVisitorsNow() >= room.getData().getVisitorsMax())) {
                    continue;
                }

                rooms.add(room);
            }
        }

        if (category.isPublicSpaces()) {
            RoomManager.getInstance().sortPublicRooms(rooms);
        } else if (category.isRanking()) {
            // best rated first, as RoomRatings listed them
        } else {
            RoomManager.getInstance().sortRooms(rooms);
        }


        player.send(new NAVNODEINFO(player, category, rooms, hideFull, subCategories, categoryCurrentVisitors, categoryMaxVisitors, player.getDetails().getFuseRights()));
    }

    /**
     * One public room, as a node of its category. A room whose category doesn't exist or is hidden is entered too: it
     * comes as a node of the public root.
     */
    private void sendPublicRoom(Player player, Room room, boolean hideFull) {
        NavigatorCategory category = room.getCategory();
        boolean listed = category != null && !category.isHidden();

        if (listed && !hasFuse(player, category)) {
            return;
        }

        player.send(new NAVNODEINFO_ROOM(hideFull, room, listed ? category.getId() : PUBLIC_ROOT_CATEGORY));
    }

    private static boolean hasFuse(Player player, NavigatorCategory category) {
        return player.getDetails().getFuseRights().stream().anyMatch(r -> r.getFuse().equalsIgnoreCase(category.getFuseAccess()));
    }
}
