using System.Collections.ObjectModel;
using System.IO;
using System.Windows;
using System.Windows.Controls;
namespace Raspisanie8B.Windows;
public partial class MainWindow : Window
{
    private readonly SupabaseService _api=new();
    private readonly ObservableCollection<HistoryEntry> _history=[];
    private string? _adminPin;
    private ScheduleLesson? _selectedLesson;
    private readonly string _deviceId;
    public MainWindow()
    {
        InitializeComponent(); _deviceId=LoadDeviceId(); HistoryGrid.ItemsSource=_history;
        Loaded+=async (_,_)=>await LoadInitialAsync();
    }
    private static string LoadDeviceId()
    {
        var folder=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"Raspisanie8B");
        Directory.CreateDirectory(folder); var file=Path.Combine(folder,"device.id");
        if(File.Exists(file)) return File.ReadAllText(file).Trim();
        var id=Guid.NewGuid().ToString(); File.WriteAllText(file,id); return id;
    }
    private async Task LoadInitialAsync()
    {
        try {
            var device=await _api.RegisterDevice(_deviceId);
            if(device.Banned){MessageBox.Show(string.IsNullOrWhiteSpace(device.Reason)?"Доступ к приложению ограничен.":device.Reason,"Расписание 8Б",MessageBoxButton.OK,MessageBoxImage.Warning);Close();return;}
            await LoadScheduleAsync(); StatusText.Text="Синхронизировано с Supabase";
        } catch(Exception ex) {
            StatusText.Text="Нет соединения с сервером";
            try { await LoadScheduleAsync(); } catch { MessageBox.Show(ex.Message,"Не удалось загрузить расписание",MessageBoxButton.OK,MessageBoxImage.Warning); }
        }
    }
    private async Task LoadScheduleAsync()
    {
        var rows=await _api.GetSchedule();
        WeekGrid.ItemsSource=rows.OrderBy(x=>x.Weekday).ThenBy(x=>x.LessonNumber).ToList();
        var day=(int)DateTime.Now.DayOfWeek; if(day==0||day>5) day=1;
        var today=rows.Where(x=>x.Weekday==day).OrderBy(x=>x.LessonNumber).ToList();
        TodayGrid.ItemsSource=today;
        PageEyebrow.Text=day switch{1=>"ПОНЕДЕЛЬНИК",2=>"ВТОРНИК",3=>"СРЕДА",4=>"ЧЕТВЕРГ",_=>"ПЯТНИЦА"};
        PageTitle.Text="Расписание на сегодня"; PageSubtitle.Text=$"{DateTime.Now:dd MMMM} · {today.Count} уроков";
    }
    private void Today_Click(object sender,RoutedEventArgs e){Pages.SelectedItem=TodayTab;PageTitle.Text="Расписание на сегодня";}
    private void Week_Click(object sender,RoutedEventArgs e){Pages.SelectedItem=WeekTab;PageTitle.Text="Расписание на неделю";PageEyebrow.Text="ПОНЕДЕЛЬНИК — ПЯТНИЦА";}
    private async void History_Click(object sender,RoutedEventArgs e){Pages.SelectedItem=HistoryTab;PageTitle.Text="История изменений";PageEyebrow.Text="ИЗМЕНЕНИЯ РАСПИСАНИЯ";if(_adminPin!=null)await LoadHistoryAsync();}
    private void Admin_Click(object sender,RoutedEventArgs e){Pages.SelectedItem=AdminTab;PageTitle.Text="Администрирование";PageEyebrow.Text="ЗАЩИЩЁННЫЙ ДОСТУП";}
    private async void Login_Click(object sender,RoutedEventArgs e)
    {
        AdminMessage.Text="Проверка PIN…";
        try {
            if(!await _api.ValidatePin(PinBox.Password)){AdminMessage.Text="Неверный PIN";return;}
            _adminPin=PinBox.Password; PinBox.Clear(); LoginPanel.Visibility=Visibility.Collapsed; EditorPanel.Visibility=Visibility.Visible;
            AdminMessage.Text="Доступ разрешён"; await RefreshAdminAsync();
        } catch(Exception ex){AdminMessage.Text=ex.Message;}
    }
    private async Task RefreshAdminAsync()
    {
        if(_adminPin==null)return;
        try { var rows=await _api.GetAdminSchedule(_adminPin);AdminGrid.ItemsSource=rows;EditorMessage.Text=$"Загружено уроков: {rows.Count}";await LoadHistoryAsync(); }
        catch(Exception ex){EditorMessage.Text=ex.Message;}
    }
    private async Task LoadHistoryAsync()
    {
        if(_adminPin==null)return;
        try { var rows=await _api.GetHistory(_adminPin);_history.Clear();foreach(var row in rows)_history.Add(row); }
        catch(Exception ex){StatusText.Text=ex.Message;}
    }
    private void AdminGrid_SelectionChanged(object sender,SelectionChangedEventArgs e)
    {
        _selectedLesson=AdminGrid.SelectedItem as ScheduleLesson;if(_selectedLesson==null)return;
        SubjectBox.Text=_selectedLesson.Subject;StartBox.Text=_selectedLesson.StartsAt[..Math.Min(5,_selectedLesson.StartsAt.Length)];EndBox.Text=_selectedLesson.EndsAt[..Math.Min(5,_selectedLesson.EndsAt.Length)];
    }
    private async void SaveLesson_Click(object sender,RoutedEventArgs e)
    {
        if(_adminPin==null||_selectedLesson==null){EditorMessage.Text="Сначала выбери урок.";return;}
        if(!TimeSpan.TryParse(StartBox.Text,out var start)||!TimeSpan.TryParse(EndBox.Text,out var end)||end<=start||string.IsNullOrWhiteSpace(SubjectBox.Text)){EditorMessage.Text="Проверь предмет и время (например, 08:00).";return;}
        try {
            _selectedLesson.Subject=SubjectBox.Text.Trim();_selectedLesson.StartsAt=start.ToString(@"hh\:mm");_selectedLesson.EndsAt=end.ToString(@"hh\:mm");
            await _api.SaveLesson(_adminPin,_selectedLesson);EditorMessage.Text="Изменения сохранены.";await LoadScheduleAsync();await RefreshAdminAsync();
        } catch(Exception ex){EditorMessage.Text=ex.Message;}
    }
    private async void RefreshAdmin_Click(object sender,RoutedEventArgs e)=>await RefreshAdminAsync();
}