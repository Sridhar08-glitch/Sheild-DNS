using ShieldDNS.Core.Models;
using System.Globalization;
using System.Windows.Data;

namespace ShieldDNS.Views;

/// <summary>Converts ShieldLevel enum ↔ ComboBox SelectedIndex (0/1/2).</summary>
[ValueConversion(typeof(ShieldLevel), typeof(int))]
public class LevelToIndexConverter : IValueConverter
{
    public static readonly LevelToIndexConverter Instance = new();

    public object Convert(object value, Type t, object p, CultureInfo c) =>
        value is ShieldLevel l ? (int)l : 0;

    public object ConvertBack(object value, Type t, object p, CultureInfo c) =>
        value is int i ? (ShieldLevel)i : ShieldLevel.Normal;
}

/// <summary>Converts ShieldLevel ↔ RadioButton IsChecked using ConverterParameter as target level index.</summary>
[ValueConversion(typeof(ShieldLevel), typeof(bool))]
public class LevelToBoolConverter : IValueConverter
{
    public static readonly LevelToBoolConverter Instance = new();

    public object Convert(object value, Type t, object p, CultureInfo c)
    {
        if (value is ShieldLevel l && p is string s && int.TryParse(s, out int target))
            return (int)l == target;
        return false;
    }

    public object ConvertBack(object value, Type t, object p, CultureInfo c)
    {
        if (value is true && p is string s && int.TryParse(s, out int target))
            return (ShieldLevel)target;
        return Binding.DoNothing;
    }
}
