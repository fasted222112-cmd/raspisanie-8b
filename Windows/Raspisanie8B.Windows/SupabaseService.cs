using System.Net.Http;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
namespace Raspisanie8B.Windows;
public sealed class SupabaseService
{
    public const string ProjectUrl = "https://ggmwrekogdyxryfmugkw.supabase.co";
    private const string PublishableKey = "sb_publishable_n-MWAIWgJVPJwdlVANlQgQ_cyG9F7lG";
    private static readonly HttpClient Http = new() { Timeout = TimeSpan.FromSeconds(20) };
    private static HttpRequestMessage Request(string path, HttpMethod method, object? body = null)
    {
        var request = new HttpRequestMessage(method, ProjectUrl + path);
        request.Headers.Add("apikey", PublishableKey);
        request.Headers.Accept.Add(new MediaTypeWithQualityHeaderValue("application/json"));
        if (body is not null) request.Content = new StringContent(JsonSerializer.Serialize(body), Encoding.UTF8, "application/json");
        return request;
    }
    private static async Task<JsonDocument> Send(string path, HttpMethod method, object? body = null)
    {
        using var request = Request(path, method, body);
        using var response = await Http.SendAsync(request);
        var raw = await response.Content.ReadAsStringAsync();
        if (!response.IsSuccessStatusCode) throw new InvalidOperationException($"Сервер вернул {(int)response.StatusCode}: {raw}");
        return JsonDocument.Parse(string.IsNullOrWhiteSpace(raw) ? "{}" : raw);
    }
    private static JsonElement ArrayRoot(JsonDocument doc)
    {
        var root=doc.RootElement;
        if(root.ValueKind==JsonValueKind.Array) return root;
        if(root.ValueKind==JsonValueKind.Object && root.TryGetProperty("data",out var data)) return data;
        return root;
    }
    public async Task<List<ScheduleLesson>> GetSchedule()
    {
        using var d=await Send("/rest/v1/schedule_lessons?select=*&order=weekday.asc,lesson_number.asc",HttpMethod.Get);
        return JsonSerializer.Deserialize<List<ScheduleLesson>>(ArrayRoot(d).GetRawText()) ?? [];
    }
    public async Task<bool> ValidatePin(string pin)
    {
        using var d=await Send("/rest/v1/rpc/admin_validate_pin",HttpMethod.Post,new {p_pin=pin});
        return d.RootElement.TryGetProperty("valid",out var v)&&v.GetBoolean();
    }
    public async Task<List<ScheduleLesson>> GetAdminSchedule(string pin)
    {
        using var d=await Send("/rest/v1/rpc/admin_fetch_schedule",HttpMethod.Post,new {p_pin=pin});
        return JsonSerializer.Deserialize<List<ScheduleLesson>>(ArrayRoot(d).GetRawText()) ?? [];
    }
    public async Task<List<HistoryEntry>> GetHistory(string pin)
    {
        using var d=await Send("/rest/v1/rpc/admin_fetch_history",HttpMethod.Post,new {p_pin=pin});
        return JsonSerializer.Deserialize<List<HistoryEntry>>(ArrayRoot(d).GetRawText()) ?? [];
    }
    public async Task SaveLesson(string pin,ScheduleLesson lesson)
    {
        using var d=await Send("/rest/v1/rpc/admin_update_lesson",HttpMethod.Post,new {
            p_pin=pin,p_weekday=lesson.Weekday,p_lesson_number=lesson.LessonNumber,
            p_subject=lesson.Subject,p_starts_at=lesson.StartsAt,p_ends_at=lesson.EndsAt
        });
    }
    public async Task<(bool Banned,string Reason)> RegisterDevice(string id)
    {
        using var d=await Send("/rest/v1/rpc/device_ping",HttpMethod.Post,new {
            p_device_id=id,p_device_name=Environment.MachineName,p_manufacturer="Windows",
            p_model=Environment.OSVersion.VersionString,p_app_version="1.0.0"
        });
        var r=d.RootElement;
        return (r.TryGetProperty("banned",out var b)&&b.GetBoolean(),r.TryGetProperty("reason",out var reason)?reason.GetString()??"": "");
    }
}