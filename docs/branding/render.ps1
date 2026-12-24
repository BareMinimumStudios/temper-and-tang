param([string]$Capture = "$PSScriptRoot/strike.png")
Add-Type -AssemblyName System.Drawing
$dir=$PSScriptRoot
function Paint-Box($x,$y,$w,$h,$color){
 $brush=[Drawing.SolidBrush]::new([Drawing.ColorTranslator]::FromHtml('#'+$color))
 $g.FillRectangle($brush,$x,$y,$w,$h)
 $brush.Dispose()
}
function Set-Lettering($line,$size,$style,$cx,$cy,$color){
 $path=[Drawing.Drawing2D.GraphicsPath]::new()
 $font=[Drawing.FontFamily]::new('Georgia')
 $path.AddString($line,$font,[int]$style,$size,[Drawing.PointF]::new(0,0),[Drawing.StringFormat]::GenericTypographic)
 $bounds=$path.GetBounds()
 $g.TranslateTransform(($cx-$bounds.X-$bounds.Width/2),($cy-$bounds.Y-$bounds.Height/2))
 $brush=[Drawing.SolidBrush]::new([Drawing.ColorTranslator]::FromHtml('#'+$color))
 $g.FillPath($brush,$path)
 $g.ResetTransform()
 $brush.Dispose()
 $path.Dispose()
 $font.Dispose()
}
$ink='211D1A'
$frame='544035'
$ivory='EEDFC3'
$shade='C6AE8F'
$coal='A98D74'
$copper='C77A50'
$ember='EE9653'
$light='FFD18A'
function Draw-Emblem($left,$top,$scale){
 $g.TranslateTransform($left,$top)
 $g.ScaleTransform($scale,$scale)
 Paint-Box 0 0 32 32 $ink
 Paint-Box 1 1 30 30 $frame
 Paint-Box 2 2 28 28 $ink

 # Hot billet and three flecks of scale
 Paint-Box 8 8 2 2 $ember
 Paint-Box 11 5 1 1 $light
 Paint-Box 22 6 2 2 $copper
 Paint-Box 21 8 1 1 $ember
 Paint-Box 12 10 10 3 $copper
 Paint-Box 13 9 8 1 $ember
 Paint-Box 12 10 9 2 $ember
 Paint-Box 14 10 5 1 $light
 Paint-Box 13 11 2 1 $light

 # The horn and heel taper into the waist.
 Paint-Box 5 13 23 3 $ivory
 Paint-Box 6 16 20 1 $ivory
 Paint-Box 8 17 16 1 $ivory
 Paint-Box 10 18 12 1 $shade
 Paint-Box 12 19 9 4 $ivory
 Paint-Box 12 19 9 1 $shade
 Paint-Box 20 20 1 3 $shade
 Paint-Box 10 22 13 1 $ivory
 Paint-Box 9 23 15 1 $ivory
 Paint-Box 8 24 17 1 $ivory
 Paint-Box 8 25 17 1 $shade
 Paint-Box 8 26 4 1 $coal
 Paint-Box 21 26 4 1 $coal
 $g.ResetTransform()
}
$bmp=[Drawing.Bitmap]::new(512,512)
$g=[Drawing.Graphics]::FromImage($bmp)
Draw-Emblem 0 0 16
$bmp.Save("$dir/icon.png",[Drawing.Imaging.ImageFormat]::Png)
$g.Dispose()
$bmp.Dispose()


$bmp=[Drawing.Bitmap]::new(1800,600)
$g=[Drawing.Graphics]::FromImage($bmp)
Paint-Box 0 0 1800 600 $ink
Paint-Box 18 18 1764 564 $frame
Paint-Box 20 20 1760 560 $ink
Paint-Box 27 27 1746 546 '362C26'
Paint-Box 29 29 1742 542 $ink
Draw-Emblem 447 75 4
Paint-Box 189 388 645 3 'CA8056'
$g.SmoothingMode=[Drawing.Drawing2D.SmoothingMode]::AntiAlias
Set-Lettering 'Temper & Tang' 103 1 511 307 $ivory
Set-Lettering 'Hands-on smithing and jewelry for Minecraft' 35 0 511 443 'DCC7A9'
Paint-Box 1015 40 746 521 'A96C48'
if($Capture){
 $img=[Drawing.Image]::FromFile($Capture)
 $g.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
 $g.DrawImage($img,[Drawing.Rectangle]::new(1019,43,738,515),[Drawing.Rectangle]::new(0,0,738,515),[Drawing.GraphicsUnit]::Pixel)
 $img.Dispose()
}
$bmp.Save("$dir/banner.png",[Drawing.Imaging.ImageFormat]::Png)
$g.Dispose()
$bmp.Dispose()

Copy-Item "$dir/icon.png" "$dir/../../src/main/resources/assets/temperandtang/icon.png" -Force


# Export at display size so storefronts can use the PNGs without HTML scaling.
foreach($key in @('modrinth','curseforge','guide','source','community')){
 $width=@{modrinth=126;curseforge=145;guide=97;source=108;community=144}[$key]
 $bmp=[Drawing.Bitmap]::new($width,30)
 $g=[Drawing.Graphics]::FromImage($bmp)
 Paint-Box 0 0 $width 30 $ink
 Paint-Box 0 0 30 30 $frame
 $glyph=@{
  modrinth=@('001111100','011000110','110111011','101100101','101011101','001010101','110111011','011000110','001111100')
  curseforge=@('111111111','011111111','001111110','000111100','000111000','001111100','011001110','110000111','000000000')
  guide=@('000000000','111101111','100111001','100010001','100010001','100010001','111010111','000111000','000000000')
  source=@('000000000','000001000','001001100','010010010','100010001','010010010','001100100','000100000','000000000')
  community=@('000000000','111111111','100000001','101010101','100000001','111101111','001110000','001100000','000000000')
 }[$key]
 for($i=0;$i -lt 9;$i++){
    for($j=0;$j -lt 9;$j++){
        if($glyph[$i][$j] -eq '1'){Paint-Box (6+2*$j) (6+2*$i) 2 2 $light}
    }
 }
 $g.SmoothingMode=[Drawing.Drawing2D.SmoothingMode]::AntiAlias
 Set-Lettering ($key.ToUpperInvariant()) 12 1 (($width+30)/2) 15 $ivory
 $bmp.Save("$dir/$key.png",[Drawing.Imaging.ImageFormat]::Png)
 $g.Dispose()
 $bmp.Dispose()
}
