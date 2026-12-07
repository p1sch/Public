using System.Globalization;

namespace Holzwerk.Core.Zeichnen;

/// <summary>
/// Rechnet Eingaben wie "1250", "2,5*400", "(80+60)/2" oder "12,5+2*20" aus.
/// Komma und Punkt sind beide Dezimaltrennzeichen.
/// </summary>
public static class Ausdruck
{
    public static double Rechne(string text)
    {
        var p = new Leser(text.Replace(" ", ""));
        var v = p.Summe();
        if (!p.Ende) throw new FormatException($"Unerwartetes Zeichen in „{text}“.");
        return v;
    }

    public static bool Versuche(string text, out double wert)
    {
        try { wert = Rechne(text); return !double.IsNaN(wert) && !double.IsInfinity(wert); }
        catch (FormatException) { wert = 0; return false; }
    }

    private sealed class Leser(string s)
    {
        private int _i;
        public bool Ende => _i >= s.Length;
        private char Akt => _i < s.Length ? s[_i] : '\0';

        public double Summe()
        {
            var v = Produkt();
            while (Akt is '+' or '-')
            {
                var op = s[_i++];
                var r = Produkt();
                v = op == '+' ? v + r : v - r;
            }
            return v;
        }

        private double Produkt()
        {
            var v = Faktor();
            while (Akt is '*' or '/' or 'x' or '×' or ':')
            {
                var op = s[_i++];
                var r = Faktor();
                if (op is '/' or ':' && r == 0) throw new FormatException("Division durch 0.");
                v = op is '/' or ':' ? v / r : v * r;
            }
            return v;
        }

        private double Faktor()
        {
            if (Akt == '-') { _i++; return -Faktor(); }
            if (Akt == '+') { _i++; return Faktor(); }
            if (Akt == '(')
            {
                _i++;
                var v = Summe();
                if (Akt != ')') throw new FormatException("Klammer fehlt.");
                _i++;
                return v;
            }
            var start = _i;
            while (char.IsDigit(Akt) || Akt is ',' or '.') _i++;
            if (start == _i) throw new FormatException("Zahl erwartet.");
            var zahl = s[start.._i].Replace(',', '.');
            if (!double.TryParse(zahl, NumberStyles.Float, CultureInfo.InvariantCulture, out var d))
                throw new FormatException($"„{zahl}“ ist keine Zahl.");
            return d;
        }
    }
}
