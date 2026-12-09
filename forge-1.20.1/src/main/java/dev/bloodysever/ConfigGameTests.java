package dev.bloodysever;

import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.*;

@GameTestHolder(BloodySever.ID)
@PrefixGameTestTemplate(false)
public final class ConfigGameTests {
    private static void check(GameTestHelper h,boolean condition,String message){if(!condition)h.fail(message);}
    @GameTest(template="empty",batch="config_gui",timeoutTicks=20)
    public static void configRejectsMalformedAndUnauthorizedUpdates(GameTestHelper h){
        var original=ConfigValues.current();var tag=original.tag();
        check(h,ConfigValues.parse(tag)!=null,"Current settings rejected");
        tag.putDouble("severChance",Double.NaN);check(h,ConfigValues.parse(tag)==null,"NaN accepted");
        tag=original.tag();tag.putDouble("severChance",1.01);check(h,ConfigValues.parse(tag)==null,"Probability above one accepted");
        tag=original.tag();tag.putDouble("bleedDurationTicks",100.5);check(h,ConfigValues.parse(tag)==null,"Fractional tick accepted");
        tag=original.tag();tag.putInt("maxCutsPerLimb",0);check(h,ConfigValues.parse(tag)==null,"Zero cut limit accepted");
        tag=original.tag();tag.putInt("maxCutsPerLimb",17);check(h,ConfigValues.parse(tag)==null,"Excessive cut limit accepted");
        tag=original.tag();tag.putInt("maxCorpseCuts",-1);check(h,ConfigValues.parse(tag)==null,"Negative corpse cut limit accepted");
        tag=original.tag();tag.putInt("maxCorpseCuts",65);check(h,ConfigValues.parse(tag)==null,"Excessive corpse cut limit accepted");
        tag=original.tag();tag.remove("weaponTrajectoryCuts");check(h,ConfigValues.parse(tag)==null,"Partial update could reset missing values");
        var server=h.getLevel().getServer();var profile=new GameProfile(java.util.UUID.randomUUID(),"ConfigPermissionQA");var player=new ServerPlayer(server,h.getLevel(),profile);
        check(h,!ConfigPackets.canEdit(player),"Unprivileged player may edit configuration");
        check(h,!ConfigPackets.apply(player,ConfigValues.defaults().tag()),"Unprivileged update accepted");
        check(h,!ConfigPackets.apply(null,ConfigValues.defaults().tag()),"Missing sender accepted");
        check(h,ConfigValues.current().tag().equals(original.tag()),"Rejected update changed settings");h.succeed();
    }
    @GameTest(template="empty",batch="config_gui",timeoutTicks=20)
    public static void adminUpdatePersistsAllTogglesAndNumericValues(GameTestHelper h){
        var original=ConfigValues.current();var server=h.getLevel().getServer();var profile=new GameProfile(java.util.UUID.randomUUID(),"ConfigAdminQA");var player=new ServerPlayer(server,h.getLevel(),profile);
        server.getPlayerList().getOps().add(new net.minecraft.server.players.ServerOpListEntry(profile,2,false));
        try{
            check(h,ConfigPackets.canEdit(player),"Administrator cannot edit configuration");
            var changed=original.tag();changed.putDouble("severChance",.63);changed.putInt("bleedDurationTicks",1800);changed.putBoolean("weaponTrajectoryCuts",true);changed.putBoolean("allowSeverPlayers",false);
            changed.putInt("maxCutsPerLimb",4);
            changed.putBoolean("simultaneousLimbCuts",false);
            changed.putInt("maxCorpseCuts",12);
            check(h,ConfigPackets.apply(player,changed),"Valid administrator update rejected");
            check(h,SeverConfig.CHANCE.get()==.63 && SeverConfig.BLEED_TICKS.get()==1800 && SeverConfig.WEAPON_CUTS.get() && !SeverConfig.PLAYERS.get(),"Settings did not reach server config");
            check(h,ConfigValues.current().tag().equals(changed),"Applied settings differ from snapshot");
        }finally{original.apply();server.getPlayerList().deop(profile);}
        h.succeed();
    }
}
