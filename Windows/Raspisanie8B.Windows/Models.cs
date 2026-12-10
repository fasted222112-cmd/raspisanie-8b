using System.Text.Json.Serialization;
namespace Raspisanie8B.Windows;
public sealed class ScheduleLesson
{
    [JsonPropertyName("id")] public string? Id { get; set; }
    [JsonPropertyName("weekday")] public int Weekday { get; set; }
    [JsonPropertyName("lesson_number")] public int LessonNumber { get; set; }
    [JsonPropertyName("subject")] public string Subject { get; set; } = "";
    [JsonPropertyName("starts_at")] public string StartsAt { get; set; } = "";
    [JsonPropertyName("ends_at")] public string EndsAt { get; set; } = "";
    public string DayName => Weekday switch { 1=>"Понедельник",2=>"Вторник",3=>"Среда",4=>"Четверг",5=>"Пятница",_=>"—" };
}
public sealed class HistoryEntry
{
    [JsonPropertyName("id")] public long Id { get; set; }
    [JsonPropertyName("changed_at")] public DateTimeOffset ChangedAt { get; set; }
    [JsonPropertyName("weekday")] public int Weekday { get; set; }
    [JsonPropertyName("lesson_number")] public int LessonNumber { get; set; }
    [JsonPropertyName("action")] public string Action { get; set; } = "";
    [JsonPropertyName("old_subject")] public string? OldSubject { get; set; }
    [JsonPropertyName("new_subject")] public string? NewSubject { get; set; }
    public string DayName => Weekday switch { 1=>"Пн",2=>"Вт",3=>"Ср",4=>"Чт",5=>"Пт",_=>"—" };
    public string ChangeText => $"{OldSubject ?? "—"} → {NewSubject ?? "—"}";
}