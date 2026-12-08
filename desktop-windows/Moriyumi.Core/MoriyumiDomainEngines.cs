using System.Text.RegularExpressions;

namespace Moriyumi.Core;

public sealed record MilestoneDef(string Id, string TitleAr, string SubtitleAr, int TargetValue, bool IsStreak, string Rarity);

public sealed record MilestoneProgress(MilestoneDef Def, int CurrentValue, bool IsUnlocked)
{
    public float Progress => Math.Clamp(CurrentValue / (float)Math.Max(1, Def.TargetValue), 0f, 1f);
}

public static class MoriyumiDomainEngines
{
    public static readonly IReadOnlyList<MilestoneDef> Milestones = new List<MilestoneDef>
    {
        new("ms_words_100", "الشرارة الأولى", "اكتب 100 كلمة في خزنتك", 100, false, "COMMON"),
        new("ms_words_500", "بداية كاتب", "اكتب 500 كلمة إجمالية", 500, false, "COMMON"),
        new("ms_words_1000", "نادي الألف كلمة", "اكتب 1,000 كلمة إجمالية", 1_000, false, "RARE"),
        new("ms_words_2500", "حبر متدفق", "اكتب 2,500 كلمة إجمالية", 2_500, false, "RARE"),
        new("ms_words_5000", "مؤلّف واثق", "اكتب 5,000 كلمة إجمالية", 5_000, false, "EPIC"),
        new("ms_words_10000", "عشرة آلاف كلمة", "اكتب 10,000 كلمة إجمالية", 10_000, false, "EPIC"),
        new("ms_words_25000", "مخطوطة كاملة", "اكتب 25,000 كلمة إجمالية", 25_000, false, "LEGENDARY"),
        new("ms_words_50000", "روائي موريومي", "اكتب 50,000 كلمة إجمالية", 50_000, false, "LEGENDARY"),
        new("ms_words_100000", "أسطورة الكلمات", "اكتب 100,000 كلمة إجمالية", 100_000, false, "MYTHIC"),
        new("ms_streak_3", "إيقاع هادئ", "حافظ على سلسلة كتابة 3 أيام", 3, true, "COMMON"),
        new("ms_streak_7", "أسبوع التزام", "حافظ على سلسلة كتابة 7 أيام", 7, true, "RARE"),
        new("ms_streak_14", "عادة راسخة", "حافظ على سلسلة كتابة 14 يوماً", 14, true, "EPIC"),
        new("ms_streak_30", "شهر من الإبداع", "حافظ على سلسلة كتابة 30 يوماً", 30, true, "LEGENDARY"),
        new("ms_streak_100", "مائة يوم مضيء", "حافظ على سلسلة كتابة 100 يوم", 100, true, "MYTHIC"),
    };

    private static readonly Regex PunctuationRegex = new(@"[#*_`>\[\]()!.,،؛:؟""'«»\-—/\\]+", RegexOptions.Compiled);

    public static int CountWords(string? text)
    {
        if (string.IsNullOrWhiteSpace(text)) return 0;
        var count = 0;
        var inWord = false;
        foreach (var ch in text)
        {
            if (!char.IsWhiteSpace(ch) && !inWord)
            {
                count++;
                inWord = true;
            }
            else if (char.IsWhiteSpace(ch))
            {
                inWord = false;
            }
        }
        return count;
    }

    public static int CountSubstantiveWords(string? text)
    {
        if (string.IsNullOrWhiteSpace(text)) return 0;
        var tokens = PunctuationRegex.Replace(text, " ")
            .Split((char[]?)null, StringSplitOptions.RemoveEmptyEntries)
            .Where(t => t.Length >= 2)
            .ToList();
        if (tokens.Count == 0) return 0;
        if (tokens.Count < 25) return tokens.Count;

        var freq = new Dictionary<string, int>(StringComparer.OrdinalIgnoreCase);
        foreach (var t in tokens)
        {
            freq[t] = freq.GetValueOrDefault(t) + 1;
        }
        var topTwo = freq.Values.OrderByDescending(v => v).Take(2).Sum();
        return (topTwo / (float)tokens.Count) > 0.70f
            ? Math.Min(freq.Count * 3, tokens.Count)
            : tokens.Count;
    }

    public static string DeriveDisplayTitle(string? explicitTitle, string? content)
    {
        var clean = (explicitTitle ?? "").Trim();
        if (clean.Length > 0) return clean;
        if (!string.IsNullOrWhiteSpace(content))
        {
            foreach (var rawLine in content.Split('\n'))
            {
                var trimmed = rawLine.Trim().TrimStart('#', '>', '-', '*', ' ', '\t');
                if (trimmed.Length > 0)
                    return trimmed.Length > 64 ? trimmed[..64] : trimmed;
            }
        }
        return "ملاحظة جديدة";
    }

    /// <summary>
    /// Calm milestone-based writing gamification (v6.0 «ريماي» — zero 40-word spam!).
    /// </summary>
    public static MilestoneDef? RecordWritingDelta(GamificationState state, int addedWords, string todayKey, string yesterdayKey)
    {
        var safeWords = Math.Max(0, addedWords);
        if (safeWords == 0) return null;

        var nextStreak = state.LastActiveDate == todayKey
            ? Math.Max(1, state.CurrentStreak)
            : state.LastActiveDate == yesterdayKey
                ? state.CurrentStreak + 1
                : 1;
        var prevLongest = state.LongestStreak;
        var nextLongest = Math.Max(nextStreak, prevLongest);
        var prevWords = state.TotalWords;
        var nextWords = prevWords + safeWords;

        state.CurrentStreak = nextStreak;
        state.LongestStreak = nextLongest;
        state.LastActiveDate = todayKey;
        state.TotalWords = nextWords;
        state.TotalXp += Math.Max(5, safeWords / 4);

        var baseToday = state.DailyWordsDate == todayKey
            ? state.DailyWordsToday
            : state.DailyWordsHistory.GetValueOrDefault(todayKey);
        state.DailyWordsToday = baseToday + safeWords;
        state.DailyWordsDate = todayKey;
        state.DailyWordsHistory[todayKey] = state.DailyWordsToday;

        if (state.DailyWordsToday >= Math.Max(50, state.DailyWordGoal) && state.DailyGoalLastMetDate != todayKey)
        {
            state.DailyGoalStreak = state.DailyGoalLastMetDate == yesterdayKey ? state.DailyGoalStreak + 1 : 1;
            state.LongestDailyGoalStreak = Math.Max(state.DailyGoalStreak, state.LongestDailyGoalStreak);
            state.DailyGoalLastMetDate = todayKey;
            state.TotalGoalDaysCompleted += 1;
            state.TotalXp += 120;
            if (state.AutoIncreaseGoalEnabled && state.TotalGoalDaysCompleted % Math.Max(1, state.GoalIncreaseEveryDays) == 0)
            {
                state.DailyWordGoal = Math.Min(20_000, state.DailyWordGoal + Math.Max(10, state.GoalIncreaseStep));
            }
        }

        var unlockedSet = new HashSet<string>(state.UnlockedMilestones);
        var crossed = Milestones.FirstOrDefault(ms =>
            !unlockedSet.Contains(ms.Id) &&
            (ms.IsStreak
                ? nextLongest >= ms.TargetValue && prevLongest < ms.TargetValue
                : nextWords >= ms.TargetValue && prevWords < ms.TargetValue));

        if (crossed != null)
        {
            state.UnlockedMilestones.Add(crossed.Id);
            state.UnseenAchievementsCount += 1;
            state.TotalXp += crossed.Rarity switch
            {
                "MYTHIC" => 250,
                "LEGENDARY" => 100,
                "EPIC" => 50,
                "RARE" => 25,
                _ => 10,
            };
        }
        return crossed;
    }

    public static IReadOnlyList<MilestoneProgress> BuildMilestoneProgress(GamificationState state)
    {
        var unlockedSet = new HashSet<string>(state.UnlockedMilestones);
        return Milestones.Select(ms =>
        {
            var cur = ms.IsStreak ? Math.Max(state.CurrentStreak, state.LongestStreak) : state.TotalWords;
            return new MilestoneProgress(ms, cur, unlockedSet.Contains(ms.Id) || cur >= ms.TargetValue);
        }).ToList();
    }
}
