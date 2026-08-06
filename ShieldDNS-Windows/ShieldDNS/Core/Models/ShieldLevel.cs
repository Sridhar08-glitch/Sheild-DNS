namespace ShieldDNS.Core.Models;

public enum ShieldLevel
{
    Normal = 0,
    Aggressive = 1,
    Nuclear = 2
}

public static class ShieldLevelExtensions
{
    public static string DisplayName(this ShieldLevel level) => level switch
    {
        ShieldLevel.Normal => "Normal",
        ShieldLevel.Aggressive => "Aggressive",
        ShieldLevel.Nuclear => "Nuclear",
        _ => "Normal"
    };

    public static string Description(this ShieldLevel level) => level switch
    {
        ShieldLevel.Normal => "Blocks known ads and trackers",
        ShieldLevel.Aggressive => "Blocks ads, trackers, and suspicious domains",
        ShieldLevel.Nuclear => "Maximum blocking — may affect some sites",
        _ => ""
    };

    public static bool ScoreThresholdsEnabled(this ShieldLevel level) => level != ShieldLevel.Normal;
    public static bool ChainAutoblockEnabled(this ShieldLevel level) => level != ShieldLevel.Normal;
    public static bool BurstDetectionEnabled(this ShieldLevel level) => level == ShieldLevel.Nuclear;
    public static int ConservativeThreshold(this ShieldLevel _) => 90;
}
