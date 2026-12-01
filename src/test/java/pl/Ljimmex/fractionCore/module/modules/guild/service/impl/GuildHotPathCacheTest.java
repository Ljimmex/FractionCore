package pl.Ljimmex.fractionCore.module.modules.guild.service.impl;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;
import pl.Ljimmex.fractionCore.config.ModuleConfig;
import pl.Ljimmex.fractionCore.database.async.DatabaseExecutor;
import pl.Ljimmex.fractionCore.database.dao.CuboidDao;
import pl.Ljimmex.fractionCore.database.dao.GuildAllyRequestDao;
import pl.Ljimmex.fractionCore.database.dao.GuildBanDao;
import pl.Ljimmex.fractionCore.database.dao.GuildDao;
import pl.Ljimmex.fractionCore.database.dao.GuildDisbandHistoryDao;
import pl.Ljimmex.fractionCore.database.dao.GuildFlagDao;
import pl.Ljimmex.fractionCore.database.dao.GuildInviteDao;
import pl.Ljimmex.fractionCore.database.dao.GuildJoinRequestDao;
import pl.Ljimmex.fractionCore.database.dao.GuildRelationDao;
import pl.Ljimmex.fractionCore.database.dao.PlayerDao;
import pl.Ljimmex.fractionCore.database.entity.GuildRank;
import pl.Ljimmex.fractionCore.database.entity.GuildRelation;
import pl.Ljimmex.fractionCore.database.entity.PlayerData;
import pl.Ljimmex.fractionCore.database.entity.RelationType;
import pl.Ljimmex.fractionCore.lang.LangManager;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GuildHotPathCacheTest {

    @Test
    void cuboidGuildLookupUsesCacheWithoutDaoFallback() throws SQLException {
        PlayerDao playerDao = mock(PlayerDao.class);
        GuildContext context = context(playerDao, mock(GuildRelationDao.class));
        Player player = mock(Player.class);
        UUID playerId = UUID.randomUUID();
        UUID guildId = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(playerId);

        assertTrue(context.getCuboidManager().getPlayerGuildId(player).isEmpty());

        PlayerData data = new PlayerData();
        data.setGuildId(guildId);
        data.setRank(GuildRank.MEMBER);
        context.getPlayerGuildCache().refresh(playerId, data);

        assertEquals(guildId, context.getCuboidManager().getPlayerGuildId(player).orElseThrow());
        verify(playerDao, never()).findByUuid(any());
    }

    @Test
    void cachedRelationWorksInBothDirectionsWithoutSingleRelationLookup() throws SQLException {
        GuildRelationDao relationDao = mock(GuildRelationDao.class);
        GuildContext context = context(mock(PlayerDao.class), relationDao);
        UUID firstGuild = UUID.randomUUID();
        UUID secondGuild = UUID.randomUUID();
        when(relationDao.findByGuild(firstGuild)).thenReturn(List.of(
                new GuildRelation(1, firstGuild, secondGuild, RelationType.ALLY, 0)
        ));

        context.getRelationManager().refreshRelationsForGuild(firstGuild);

        assertEquals(RelationType.ALLY, context.getRelationManager().getCachedRelationType(firstGuild, secondGuild));
        assertEquals(RelationType.ALLY, context.getRelationManager().getCachedRelationType(secondGuild, firstGuild));
        verify(relationDao, never()).find(any(), any());
    }

    private GuildContext context(PlayerDao playerDao, GuildRelationDao relationDao) throws SQLException {
        CuboidDao cuboidDao = mock(CuboidDao.class);
        when(cuboidDao.findAll()).thenReturn(List.of());
        return new GuildContext(
                mock(JavaPlugin.class),
                mock(DatabaseExecutor.class),
                mock(GuildDao.class),
                playerDao,
                cuboidDao,
                mock(GuildBanDao.class),
                mock(GuildInviteDao.class),
                mock(GuildJoinRequestDao.class),
                relationDao,
                mock(GuildAllyRequestDao.class),
                mock(GuildDisbandHistoryDao.class),
                mock(GuildFlagDao.class),
                mock(ModuleConfig.class),
                mock(LangManager.class)
        );
    }
}
