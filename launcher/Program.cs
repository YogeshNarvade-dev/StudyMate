using System.Diagnostics;
using System.Net.Http;

var projectRoot = FindProjectRoot(AppContext.BaseDirectory) ?? ReadConfiguredRoot();
if (projectRoot is null)
{
    Console.WriteLine("Enter the folder containing StudyMate's docker-compose.yml, or paste its path:");
    projectRoot = ValidateProjectRoot(Console.ReadLine()?.Trim().Trim('"'));
    if (projectRoot is not null) SaveConfiguredRoot(projectRoot);
}

if (projectRoot is null)
{
    Console.Error.WriteLine("That folder does not contain docker-compose.yml and docker-compose.dev.yml.");
    Pause();
    return 1;
}

var dockerExe = FindDockerCli();
if (dockerExe is null)
{
    Console.Error.WriteLine("Docker CLI was not found. Check the Docker Desktop installation.");
    Pause();
    return 1;
}
if (!TryStartDockerDesktop(dockerExe))
{
    Console.Error.WriteLine("Docker Desktop was not found. Install Docker Desktop, then run this launcher again.");
    Pause();
    return 1;
}

Console.WriteLine("Waiting for Docker Desktop to start...");
if (!await WaitForDocker(dockerExe))
{
    Console.Error.WriteLine("Docker Desktop did not become ready. Open Docker Desktop, resolve any startup prompt, and retry.");
    Pause();
    return 1;
}

if (!await DockerComposeAvailable(dockerExe))
{
    Console.Error.WriteLine("Docker Compose is unavailable. Update Docker Desktop and retry.");
    Pause();
    return 1;
}

Console.WriteLine("Starting StudyMate and its services. The first start may take a few minutes.");
Console.WriteLine("Leave this window open while using StudyMate. Press Ctrl+C here to stop the stack.");

using var compose = new Process
{
    StartInfo = new ProcessStartInfo
    {
        FileName = "docker",
        WorkingDirectory = projectRoot,
        UseShellExecute = false,
        Arguments = "compose -f docker-compose.yml -f docker-compose.dev.yml up --build --watch"
    }
};

try
{
    if (!compose.Start())
    {
        Console.Error.WriteLine("Could not start Docker Compose.");
        Pause();
        return 1;
    }

    _ = OpenBrowserWhenReady(compose);
    await compose.WaitForExitAsync();
    return compose.ExitCode;
}
catch (Exception error)
{
    Console.Error.WriteLine($"Could not start StudyMate: {error.Message}");
    Pause();
    return 1;
}

static string? FindProjectRoot(string start)
{
    var directory = new DirectoryInfo(start);
    while (directory is not null)
    {
        var valid = ValidateProjectRoot(directory.FullName);
        if (valid is not null) return valid;
        directory = directory.Parent;
    }
    return null;
}

static string? ValidateProjectRoot(string? path)
{
    if (string.IsNullOrWhiteSpace(path) || !Directory.Exists(path)) return null;
    var fullPath = Path.GetFullPath(path);
    return File.Exists(Path.Combine(fullPath, "docker-compose.yml")) &&
        File.Exists(Path.Combine(fullPath, "docker-compose.dev.yml")) ? fullPath : null;
}

static string GetConfigPath() => Path.Combine(
    Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "StudyMate", "project-path.txt");

static string? ReadConfiguredRoot()
{
    try { return ValidateProjectRoot(File.ReadAllText(GetConfigPath()).Trim()); }
    catch { return null; }
}

static void SaveConfiguredRoot(string path)
{
    try
    {
        Directory.CreateDirectory(Path.GetDirectoryName(GetConfigPath())!);
        File.WriteAllText(GetConfigPath(), path);
    }
    catch { }
}

static string? FindDockerCli()
{
    var localRoot = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
    var candidates = new[]
    {
        Path.Combine(localRoot, "Programs", "DockerDesktop", "resources", "bin", "docker.exe"),
        Path.Combine(localRoot, "Programs", "DockerDesktop", "resources", "bin", "docker", "docker.exe"),
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "Docker", "Docker", "resources", "bin", "docker.exe"),
    };
    var fromPath = (Environment.GetEnvironmentVariable("PATH") ?? string.Empty)
        .Split(Path.PathSeparator, StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries)
        .Select(directory => Path.Combine(directory.Trim('"'), "docker.exe"));
    return candidates.Concat(fromPath).FirstOrDefault(File.Exists);
}

static string? FindDockerDesktop(string dockerExe)
{
    var localRoot = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
    var candidates = new List<string>
    {
        Path.Combine(localRoot, "Programs", "DockerDesktop", "Docker Desktop.exe"),
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "Docker", "Docker", "Docker Desktop.exe"),
        Path.Combine(localRoot, "Programs", "Docker", "Docker", "Docker Desktop.exe")
    };
    var directory = new FileInfo(dockerExe).Directory;
    for (var i = 0; i < 4 && directory is not null; i++) directory = directory.Parent;
    if (directory is not null) candidates.Insert(0, Path.Combine(directory.FullName, "Docker Desktop.exe"));
    return candidates.FirstOrDefault(File.Exists);
}

static bool TryStartDockerDesktop(string dockerExe)
{
    if (TryDockerCommand(dockerExe, "info", 3000)) return true;
    var desktop = FindDockerDesktop(dockerExe);
    if (desktop is null) return false;
    try
    {
        Process.Start(new ProcessStartInfo(desktop) { UseShellExecute = true });
        return true;
    }
    catch { return false; }
}

static async Task<bool> WaitForDocker(string dockerExe)
{
    for (var attempt = 0; attempt < 90; attempt++)
    {
        if (TryDockerCommand(dockerExe, "info", 5000)) return true;
        await Task.Delay(2000);
    }
    return false;
}

static async Task<bool> DockerComposeAvailable(string dockerExe)
{
    try
    {
        using var process = Process.Start(new ProcessStartInfo
        {
            FileName = dockerExe,
            Arguments = "compose version",
            UseShellExecute = false,
            RedirectStandardOutput = true,
            RedirectStandardError = true,
            CreateNoWindow = true
        });
        if (process is null) return false;
        await process.WaitForExitAsync();
        return process.ExitCode == 0;
    }
    catch { return false; }
}

static bool TryDockerCommand(string dockerExe, string arguments, int timeoutMs)
{
    try
    {
        using var process = Process.Start(new ProcessStartInfo
        {
            FileName = dockerExe,
            Arguments = arguments,
            UseShellExecute = false,
            RedirectStandardOutput = true,
            RedirectStandardError = true,
            CreateNoWindow = true
        });
        return process is not null && process.WaitForExit(timeoutMs) && process.ExitCode == 0;
    }
    catch { return false; }
}
static async Task OpenBrowserWhenReady(Process compose)
{
    using var client = new HttpClient { Timeout = TimeSpan.FromSeconds(2) };
    var deadline = DateTime.UtcNow.AddMinutes(10);
    while (!compose.HasExited && DateTime.UtcNow < deadline)
    {
        try
        {
            using var response = await client.GetAsync("http://localhost:5173");
            if (response.IsSuccessStatusCode)
            {
                Console.WriteLine("StudyMate is ready at http://localhost:5173");
                Process.Start(new ProcessStartInfo("http://localhost:5173") { UseShellExecute = true });
                return;
            }
        }
        catch { }
        await Task.Delay(2000);
    }
    if (!compose.HasExited)
        Console.WriteLine("StudyMate is taking longer than expected. Open http://localhost:5173 when it is ready.");
}

static void Pause()
{
    Console.WriteLine("Press any key to close this window.");
    Console.ReadKey(true);
}
