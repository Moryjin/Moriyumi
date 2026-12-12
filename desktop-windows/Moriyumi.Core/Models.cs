using System.Text.Json.Serialization;

namespace Moriyumi.Core;

public static class MoriyumiReleaseInfo
{
    public const string BrandName = "VÆLITH";
    public const string BrandAr = "فاليث";
    public const string VersionName = "1.0.0";
    public const int VersionCode = 80000;
    public const string CodenameAr = "رين";
    public const string CodenameEn = "Ren";
    public const string DisplayTagAr = "VÆLITH 1.0.0 «رين»";
    public const string DisplayTagFull = "VÆLITH 1.0.0 — رين (Ren) · Windows Edition";
}

public sealed class NoteAttachment
{
    [JsonPropertyName("id")] public string Id { get; set; } = "";
    [JsonPropertyName("type")] public string Type { get; set; } = "IMAGE";
    [JsonPropertyName("name")] public string Name { get; set; } = "";
    [JsonPropertyName("uri")] public string Uri { get; set; } = "";
    [JsonPropertyName("sizeBytes")] public long SizeBytes { get; set; }
    [JsonPropertyName("durationSec")] public int DurationSec { get; set; }
    [JsonPropertyName("createdAtMs")] public long CreatedAtMs { get; set; }
}

public sealed class NoteItem
{
    [JsonPropertyName("id")] public string Id { get; set; } = "";
    [JsonPropertyName("title")] public string Title { get; set; } = "";
    [JsonPropertyName("content")] public string Content { get; set; } = "";
    [JsonPropertyName("folderId")] public string? FolderId { get; set; }
    [JsonPropertyName("tagIds")] public List<string> TagIds { get; set; } = new();
    [JsonPropertyName("isFavorite")] public bool IsFavorite { get; set; }
    [JsonPropertyName("isPinned")] public bool IsPinned { get; set; }
    [JsonPropertyName("isTrashed")] public bool IsTrashed { get; set; }
    [JsonPropertyName("trashedAtMs")] public long? TrashedAtMs { get; set; }
    [JsonPropertyName("timeSpentSec")] public long TimeSpentSec { get; set; }
    [JsonPropertyName("attachments")] public List<NoteAttachment> Attachments { get; set; } = new();
    [JsonPropertyName("createdAtMs")] public long CreatedAtMs { get; set; } = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
    [JsonPropertyName("updatedAtMs")] public long UpdatedAtMs { get; set; } = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
    [JsonPropertyName("treeId")] public string? TreeId { get; set; }
    [JsonPropertyName("parentNoteId")] public string? ParentNoteId { get; set; }
    [JsonPropertyName("treeWordGoal")] public int TreeWordGoal { get; set; } = 500;
    [JsonPropertyName("treeVisualStyle")] public string TreeVisualStyle { get; set; } = "ORGANIC_TREE";
    [JsonPropertyName("treeNodeSlot")] public int TreeNodeSlot { get; set; } = -1;
    [JsonPropertyName("treeNodePosX")] public float? TreeNodePosX { get; set; }
    [JsonPropertyName("treeNodePosY")] public float? TreeNodePosY { get; set; }
    [JsonPropertyName("treeNodeImageUri")] public string? TreeNodeImageUri { get; set; }
}

public sealed class FolderItem
{
    [JsonPropertyName("id")] public string Id { get; set; } = "";
    [JsonPropertyName("name")] public string Name { get; set; } = "";
    [JsonPropertyName("colorHex")] public string ColorHex { get; set; } = "#7BE3FF";
    [JsonPropertyName("createdAtMs")] public long CreatedAtMs { get; set; } = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
}

public sealed class TagItem
{
    [JsonPropertyName("id")] public string Id { get; set; } = "";
    [JsonPropertyName("name")] public string Name { get; set; } = "";
    [JsonPropertyName("colorHex")] public string ColorHex { get; set; } = "#5CD6C0";
}

public sealed class DiagramNode
{
    [JsonPropertyName("id")] public string Id { get; set; } = "";
    [JsonPropertyName("label")] public string Label { get; set; } = "";
    [JsonPropertyName("shape")] public string Shape { get; set; } = "PROCESS";
    [JsonPropertyName("x")] public float X { get; set; }
    [JsonPropertyName("y")] public float Y { get; set; }
    [JsonPropertyName("colorHex")] public string ColorHex { get; set; } = "#7BE3FF";
    [JsonPropertyName("linkedNoteId")] public string? LinkedNoteId { get; set; }
}

public sealed class DiagramEdge
{
    [JsonPropertyName("id")] public string Id { get; set; } = "";
    [JsonPropertyName("fromNodeId")] public string FromNodeId { get; set; } = "";
    [JsonPropertyName("toNodeId")] public string ToNodeId { get; set; } = "";
    [JsonPropertyName("label")] public string Label { get; set; } = "";
}

public sealed class DiagramDocument
{
    [JsonPropertyName("id")] public string Id { get; set; } = "";
    [JsonPropertyName("title")] public string Title { get; set; } = "";
    [JsonPropertyName("nodes")] public List<DiagramNode> Nodes { get; set; } = new();
    [JsonPropertyName("edges")] public List<DiagramEdge> Edges { get; set; } = new();
    [JsonPropertyName("createdAtMs")] public long CreatedAtMs { get; set; } = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
    [JsonPropertyName("updatedAtMs")] public long UpdatedAtMs { get; set; } = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
}

public sealed class GamificationState
{
    [JsonPropertyName("totalXp")] public int TotalXp { get; set; }
    [JsonPropertyName("totalWords")] public int TotalWords { get; set; }
    [JsonPropertyName("currentStreak")] public int CurrentStreak { get; set; }
    [JsonPropertyName("longestStreak")] public int LongestStreak { get; set; }
    [JsonPropertyName("lastActiveDate")] public string LastActiveDate { get; set; } = "";
    [JsonPropertyName("unlockedStickerIds")] public List<string> UnlockedStickerIds { get; set; } = new();
    [JsonPropertyName("completedTreeIds")] public List<string> CompletedTreeIds { get; set; } = new();
    [JsonPropertyName("dailyWordGoal")] public int DailyWordGoal { get; set; } = 500;
    [JsonPropertyName("autoIncreaseGoalEnabled")] public bool AutoIncreaseGoalEnabled { get; set; } = true;
    [JsonPropertyName("goalIncreaseStep")] public int GoalIncreaseStep { get; set; } = 50;
    [JsonPropertyName("goalIncreaseEveryDays")] public int GoalIncreaseEveryDays { get; set; } = 7;
    [JsonPropertyName("dailyWordsToday")] public int DailyWordsToday { get; set; }
    [JsonPropertyName("dailyWordsDate")] public string DailyWordsDate { get; set; } = "";
    [JsonPropertyName("dailyGoalStreak")] public int DailyGoalStreak { get; set; }
    [JsonPropertyName("longestDailyGoalStreak")] public int LongestDailyGoalStreak { get; set; }
    [JsonPropertyName("dailyGoalLastMetDate")] public string DailyGoalLastMetDate { get; set; } = "";
    [JsonPropertyName("totalGoalDaysCompleted")] public int TotalGoalDaysCompleted { get; set; }
    [JsonPropertyName("dailyWordsHistory")] public Dictionary<string, int> DailyWordsHistory { get; set; } = new();
    [JsonPropertyName("unseenAchievementsCount")] public int UnseenAchievementsCount { get; set; }
    [JsonPropertyName("unlockedMilestones")] public List<string> UnlockedMilestones { get; set; } = new();
}

public sealed class MoriyumiSettings
{
    [JsonPropertyName("themeMode")] public string ThemeMode { get; set; } = "MORI_GLASS";
    [JsonPropertyName("fontSizeSp")] public float FontSizeSp { get; set; } = 17f;
    [JsonPropertyName("vaultName")] public string VaultName { get; set; } = "خزنة فاليث";
    [JsonPropertyName("reduceMotion")] public bool ReduceMotion { get; set; }
    [JsonPropertyName("quietAchievements")] public bool QuietAchievements { get; set; } = true;
    [JsonPropertyName("securityEnabled")] public bool SecurityEnabled { get; set; }
    [JsonPropertyName("pinSaltHex")] public string PinSaltHex { get; set; } = "";
    [JsonPropertyName("pinHashHex")] public string PinHashHex { get; set; } = "";
    [JsonPropertyName("focusCustomReturnMessage")] public string FocusCustomReturnMessage { get; set; } = "";
}

/// <summary>
/// 100% schema-compatible with Android MoriyumiBackupBundle (v2–v6).
/// </summary>
public sealed class MoriyumiBackupBundle
{
    [JsonPropertyName("version")] public int Version { get; set; } = 6;
    [JsonPropertyName("exportedAtMs")] public long ExportedAtMs { get; set; } = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
    [JsonPropertyName("notes")] public List<NoteItem> Notes { get; set; } = new();
    [JsonPropertyName("folders")] public List<FolderItem> Folders { get; set; } = new();
    [JsonPropertyName("tags")] public List<TagItem> Tags { get; set; } = new();
    [JsonPropertyName("diagrams")] public List<DiagramDocument> Diagrams { get; set; } = new();
    [JsonPropertyName("gamification")] public GamificationState Gamification { get; set; } = new();
}

public sealed class MoriyumiVaultDocument
{
    [JsonPropertyName("version")] public int Version { get; set; } = 6;
    [JsonPropertyName("settings")] public MoriyumiSettings Settings { get; set; } = new();
    [JsonPropertyName("notes")] public List<NoteItem> Notes { get; set; } = new();
    [JsonPropertyName("folders")] public List<FolderItem> Folders { get; set; } = new();
    [JsonPropertyName("tags")] public List<TagItem> Tags { get; set; } = new();
    [JsonPropertyName("diagrams")] public List<DiagramDocument> Diagrams { get; set; } = new();
    [JsonPropertyName("gamification")] public GamificationState Gamification { get; set; } = new();
}
