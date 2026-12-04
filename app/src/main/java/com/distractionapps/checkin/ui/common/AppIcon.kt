package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.json.JSONObject
import com.distractionapps.checkin.R
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import compose.icons.FeatherIcons
import compose.icons.feathericons.Activity
import compose.icons.feathericons.Airplay
import compose.icons.feathericons.AlertCircle
import compose.icons.feathericons.AlertOctagon
import compose.icons.feathericons.AlertTriangle
import compose.icons.feathericons.AlignCenter
import compose.icons.feathericons.AlignJustify
import compose.icons.feathericons.AlignLeft
import compose.icons.feathericons.AlignRight
import compose.icons.feathericons.Anchor
import compose.icons.feathericons.Aperture
import compose.icons.feathericons.Archive
import compose.icons.feathericons.ArrowDown
import compose.icons.feathericons.ArrowDownCircle
import compose.icons.feathericons.ArrowDownLeft
import compose.icons.feathericons.ArrowDownRight
import compose.icons.feathericons.ArrowLeft
import compose.icons.feathericons.ArrowLeftCircle
import compose.icons.feathericons.ArrowRight
import compose.icons.feathericons.ArrowRightCircle
import compose.icons.feathericons.ArrowUp
import compose.icons.feathericons.ArrowUpCircle
import compose.icons.feathericons.ArrowUpLeft
import compose.icons.feathericons.ArrowUpRight
import compose.icons.feathericons.AtSign
import compose.icons.feathericons.Award
import compose.icons.feathericons.BarChart
import compose.icons.feathericons.BarChart2
import compose.icons.feathericons.Battery
import compose.icons.feathericons.BatteryCharging
import compose.icons.feathericons.Bell
import compose.icons.feathericons.BellOff
import compose.icons.feathericons.Bluetooth
import compose.icons.feathericons.Bold
import compose.icons.feathericons.Book
import compose.icons.feathericons.BookOpen
import compose.icons.feathericons.Bookmark
import compose.icons.feathericons.Box
import compose.icons.feathericons.Briefcase
import compose.icons.feathericons.Calendar
import compose.icons.feathericons.Camera
import compose.icons.feathericons.CameraOff
import compose.icons.feathericons.Cast
import compose.icons.feathericons.Check
import compose.icons.feathericons.CheckCircle
import compose.icons.feathericons.CheckSquare
import compose.icons.feathericons.ChevronDown
import compose.icons.feathericons.ChevronLeft
import compose.icons.feathericons.ChevronRight
import compose.icons.feathericons.ChevronUp
import compose.icons.feathericons.ChevronsDown
import compose.icons.feathericons.ChevronsLeft
import compose.icons.feathericons.ChevronsRight
import compose.icons.feathericons.ChevronsUp
import compose.icons.feathericons.Chrome
import compose.icons.feathericons.Circle
import compose.icons.feathericons.Clipboard
import compose.icons.feathericons.Clock
import compose.icons.feathericons.Cloud
import compose.icons.feathericons.CloudDrizzle
import compose.icons.feathericons.CloudLightning
import compose.icons.feathericons.CloudOff
import compose.icons.feathericons.CloudRain
import compose.icons.feathericons.CloudSnow
import compose.icons.feathericons.Code
import compose.icons.feathericons.Codepen
import compose.icons.feathericons.Codesandbox
import compose.icons.feathericons.Coffee
import compose.icons.feathericons.Columns
import compose.icons.feathericons.Command
import compose.icons.feathericons.Compass
import compose.icons.feathericons.Copy
import compose.icons.feathericons.CornerDownLeft
import compose.icons.feathericons.CornerDownRight
import compose.icons.feathericons.CornerLeftDown
import compose.icons.feathericons.CornerLeftUp
import compose.icons.feathericons.CornerRightDown
import compose.icons.feathericons.CornerRightUp
import compose.icons.feathericons.CornerUpLeft
import compose.icons.feathericons.CornerUpRight
import compose.icons.feathericons.Cpu
import compose.icons.feathericons.CreditCard
import compose.icons.feathericons.Crop
import compose.icons.feathericons.Crosshair
import compose.icons.feathericons.Database
import compose.icons.feathericons.Delete
import compose.icons.feathericons.Disc
import compose.icons.feathericons.Divide
import compose.icons.feathericons.DivideCircle
import compose.icons.feathericons.DivideSquare
import compose.icons.feathericons.DollarSign
import compose.icons.feathericons.Download
import compose.icons.feathericons.DownloadCloud
import compose.icons.feathericons.Dribbble
import compose.icons.feathericons.Droplet
import compose.icons.feathericons.Edit
import compose.icons.feathericons.Edit2
import compose.icons.feathericons.Edit3
import compose.icons.feathericons.ExternalLink
import compose.icons.feathericons.Eye
import compose.icons.feathericons.EyeOff
import compose.icons.feathericons.Facebook
import compose.icons.feathericons.FastForward
import compose.icons.feathericons.Feather
import compose.icons.feathericons.Figma
import compose.icons.feathericons.File
import compose.icons.feathericons.FileMinus
import compose.icons.feathericons.FilePlus
import compose.icons.feathericons.FileText
import compose.icons.feathericons.Film
import compose.icons.feathericons.Filter
import compose.icons.feathericons.Flag
import compose.icons.feathericons.Folder
import compose.icons.feathericons.FolderMinus
import compose.icons.feathericons.FolderPlus
import compose.icons.feathericons.Framer
import compose.icons.feathericons.Frown
import compose.icons.feathericons.Gift
import compose.icons.feathericons.GitBranch
import compose.icons.feathericons.GitCommit
import compose.icons.feathericons.GitMerge
import compose.icons.feathericons.GitPullRequest
import compose.icons.feathericons.Github
import compose.icons.feathericons.Gitlab
import compose.icons.feathericons.Globe
import compose.icons.feathericons.Grid
import compose.icons.feathericons.HardDrive
import compose.icons.feathericons.Hash
import compose.icons.feathericons.Headphones
import compose.icons.feathericons.Heart
import compose.icons.feathericons.HelpCircle
import compose.icons.feathericons.Hexagon
import compose.icons.feathericons.Home
import compose.icons.feathericons.Image
import compose.icons.feathericons.Inbox
import compose.icons.feathericons.Info
import compose.icons.feathericons.Instagram
import compose.icons.feathericons.Italic
import compose.icons.feathericons.Key
import compose.icons.feathericons.Layers
import compose.icons.feathericons.Layout
import compose.icons.feathericons.LifeBuoy
import compose.icons.feathericons.Link
import compose.icons.feathericons.Link2
import compose.icons.feathericons.Linkedin
import compose.icons.feathericons.List
import compose.icons.feathericons.Loader
import compose.icons.feathericons.Lock
import compose.icons.feathericons.LogIn
import compose.icons.feathericons.LogOut
import compose.icons.feathericons.Mail
import compose.icons.feathericons.Map
import compose.icons.feathericons.MapPin
import compose.icons.feathericons.Maximize
import compose.icons.feathericons.Maximize2
import compose.icons.feathericons.Meh
import compose.icons.feathericons.Menu
import compose.icons.feathericons.MessageCircle
import compose.icons.feathericons.MessageSquare
import compose.icons.feathericons.Mic
import compose.icons.feathericons.MicOff
import compose.icons.feathericons.Minimize
import compose.icons.feathericons.Minimize2
import compose.icons.feathericons.Minus
import compose.icons.feathericons.MinusCircle
import compose.icons.feathericons.MinusSquare
import compose.icons.feathericons.Monitor
import compose.icons.feathericons.Moon
import compose.icons.feathericons.MoreHorizontal
import compose.icons.feathericons.MoreVertical
import compose.icons.feathericons.MousePointer
import compose.icons.feathericons.Move
import compose.icons.feathericons.Music
import compose.icons.feathericons.Navigation
import compose.icons.feathericons.Navigation2
import compose.icons.feathericons.Octagon
import compose.icons.feathericons.Package
import compose.icons.feathericons.Paperclip
import compose.icons.feathericons.Pause
import compose.icons.feathericons.PauseCircle
import compose.icons.feathericons.PenTool
import compose.icons.feathericons.Percent
import compose.icons.feathericons.Phone
import compose.icons.feathericons.PhoneCall
import compose.icons.feathericons.PhoneForwarded
import compose.icons.feathericons.PhoneIncoming
import compose.icons.feathericons.PhoneMissed
import compose.icons.feathericons.PhoneOff
import compose.icons.feathericons.PhoneOutgoing
import compose.icons.feathericons.PieChart
import compose.icons.feathericons.Play
import compose.icons.feathericons.PlayCircle
import compose.icons.feathericons.Plus
import compose.icons.feathericons.PlusCircle
import compose.icons.feathericons.PlusSquare
import compose.icons.feathericons.Pocket
import compose.icons.feathericons.Power
import compose.icons.feathericons.Printer
import compose.icons.feathericons.Radio
import compose.icons.feathericons.RefreshCcw
import compose.icons.feathericons.RefreshCw
import compose.icons.feathericons.Repeat
import compose.icons.feathericons.Rewind
import compose.icons.feathericons.RotateCcw
import compose.icons.feathericons.RotateCw
import compose.icons.feathericons.Rss
import compose.icons.feathericons.Save
import compose.icons.feathericons.Scissors
import compose.icons.feathericons.Search
import compose.icons.feathericons.Send
import compose.icons.feathericons.Server
import compose.icons.feathericons.Settings
import compose.icons.feathericons.Share
import compose.icons.feathericons.Share2
import compose.icons.feathericons.Shield
import compose.icons.feathericons.ShieldOff
import compose.icons.feathericons.ShoppingBag
import compose.icons.feathericons.ShoppingCart
import compose.icons.feathericons.Shuffle
import compose.icons.feathericons.Sidebar
import compose.icons.feathericons.SkipBack
import compose.icons.feathericons.SkipForward
import compose.icons.feathericons.Slack
import compose.icons.feathericons.Slash
import compose.icons.feathericons.Sliders
import compose.icons.feathericons.Smartphone
import compose.icons.feathericons.Smile
import compose.icons.feathericons.Speaker
import compose.icons.feathericons.Square
import compose.icons.feathericons.Star
import compose.icons.feathericons.StopCircle
import compose.icons.feathericons.Sun
import compose.icons.feathericons.Sunrise
import compose.icons.feathericons.Sunset
import compose.icons.feathericons.Tablet
import compose.icons.feathericons.Tag
import compose.icons.feathericons.Target
import compose.icons.feathericons.Terminal
import compose.icons.feathericons.Thermometer
import compose.icons.feathericons.ThumbsDown
import compose.icons.feathericons.ThumbsUp
import compose.icons.feathericons.ToggleLeft
import compose.icons.feathericons.ToggleRight
import compose.icons.feathericons.Tool
import compose.icons.feathericons.Trash
import compose.icons.feathericons.Trash2
import compose.icons.feathericons.Trello
import compose.icons.feathericons.TrendingDown
import compose.icons.feathericons.TrendingUp
import compose.icons.feathericons.Triangle
import compose.icons.feathericons.Truck
import compose.icons.feathericons.Tv
import compose.icons.feathericons.Twitch
import compose.icons.feathericons.Twitter
import compose.icons.feathericons.Type
import compose.icons.feathericons.Umbrella
import compose.icons.feathericons.Underline
import compose.icons.feathericons.Unlock
import compose.icons.feathericons.Upload
import compose.icons.feathericons.UploadCloud
import compose.icons.feathericons.User
import compose.icons.feathericons.UserCheck
import compose.icons.feathericons.UserMinus
import compose.icons.feathericons.UserPlus
import compose.icons.feathericons.UserX
import compose.icons.feathericons.Users
import compose.icons.feathericons.Video
import compose.icons.feathericons.VideoOff
import compose.icons.feathericons.Voicemail
import compose.icons.feathericons.Volume
import compose.icons.feathericons.Volume1
import compose.icons.feathericons.Volume2
import compose.icons.feathericons.VolumeX
import compose.icons.feathericons.Watch
import compose.icons.feathericons.Wifi
import compose.icons.feathericons.WifiOff
import compose.icons.feathericons.Wind
import compose.icons.feathericons.X
import compose.icons.feathericons.XCircle
import compose.icons.feathericons.XOctagon
import compose.icons.feathericons.XSquare
import compose.icons.feathericons.Youtube
import compose.icons.feathericons.Zap
import compose.icons.feathericons.ZapOff
import compose.icons.feathericons.ZoomIn
import compose.icons.feathericons.ZoomOut

/**
 * Despachador de iconos (spec UI §1, AppIcon.tsx): un símbolo elegible por
 * el usuario es o bien un nombre Feather ("check-square") o, con prefijo
 * "mci:", un MaterialCommunityIcons ("mci:food-apple"). Feather sale de su
 * paquete Compose; MCI se dibuja con la misma fuente que usa la web
 * (res/font/material_community_icons.ttf) y su mapa de glifos (assets/mci_glyphs.json).
 */
private val featherByName: Map<String, ImageVector> = mapOf(
    "activity" to FeatherIcons.Activity,
    "airplay" to FeatherIcons.Airplay,
    "alert-circle" to FeatherIcons.AlertCircle,
    "alert-octagon" to FeatherIcons.AlertOctagon,
    "alert-triangle" to FeatherIcons.AlertTriangle,
    "align-center" to FeatherIcons.AlignCenter,
    "align-justify" to FeatherIcons.AlignJustify,
    "align-left" to FeatherIcons.AlignLeft,
    "align-right" to FeatherIcons.AlignRight,
    "anchor" to FeatherIcons.Anchor,
    "aperture" to FeatherIcons.Aperture,
    "archive" to FeatherIcons.Archive,
    "arrow-down" to FeatherIcons.ArrowDown,
    "arrow-down-circle" to FeatherIcons.ArrowDownCircle,
    "arrow-down-left" to FeatherIcons.ArrowDownLeft,
    "arrow-down-right" to FeatherIcons.ArrowDownRight,
    "arrow-left" to FeatherIcons.ArrowLeft,
    "arrow-left-circle" to FeatherIcons.ArrowLeftCircle,
    "arrow-right" to FeatherIcons.ArrowRight,
    "arrow-right-circle" to FeatherIcons.ArrowRightCircle,
    "arrow-up" to FeatherIcons.ArrowUp,
    "arrow-up-circle" to FeatherIcons.ArrowUpCircle,
    "arrow-up-left" to FeatherIcons.ArrowUpLeft,
    "arrow-up-right" to FeatherIcons.ArrowUpRight,
    "at-sign" to FeatherIcons.AtSign,
    "award" to FeatherIcons.Award,
    "bar-chart" to FeatherIcons.BarChart,
    "bar-chart-2" to FeatherIcons.BarChart2,
    "battery" to FeatherIcons.Battery,
    "battery-charging" to FeatherIcons.BatteryCharging,
    "bell" to FeatherIcons.Bell,
    "bell-off" to FeatherIcons.BellOff,
    "bluetooth" to FeatherIcons.Bluetooth,
    "bold" to FeatherIcons.Bold,
    "book" to FeatherIcons.Book,
    "book-open" to FeatherIcons.BookOpen,
    "bookmark" to FeatherIcons.Bookmark,
    "box" to FeatherIcons.Box,
    "briefcase" to FeatherIcons.Briefcase,
    "calendar" to FeatherIcons.Calendar,
    "camera" to FeatherIcons.Camera,
    "camera-off" to FeatherIcons.CameraOff,
    "cast" to FeatherIcons.Cast,
    "check" to FeatherIcons.Check,
    "check-circle" to FeatherIcons.CheckCircle,
    "check-square" to FeatherIcons.CheckSquare,
    "chevron-down" to FeatherIcons.ChevronDown,
    "chevron-left" to FeatherIcons.ChevronLeft,
    "chevron-right" to FeatherIcons.ChevronRight,
    "chevron-up" to FeatherIcons.ChevronUp,
    "chevrons-down" to FeatherIcons.ChevronsDown,
    "chevrons-left" to FeatherIcons.ChevronsLeft,
    "chevrons-right" to FeatherIcons.ChevronsRight,
    "chevrons-up" to FeatherIcons.ChevronsUp,
    "chrome" to FeatherIcons.Chrome,
    "circle" to FeatherIcons.Circle,
    "clipboard" to FeatherIcons.Clipboard,
    "clock" to FeatherIcons.Clock,
    "cloud" to FeatherIcons.Cloud,
    "cloud-drizzle" to FeatherIcons.CloudDrizzle,
    "cloud-lightning" to FeatherIcons.CloudLightning,
    "cloud-off" to FeatherIcons.CloudOff,
    "cloud-rain" to FeatherIcons.CloudRain,
    "cloud-snow" to FeatherIcons.CloudSnow,
    "code" to FeatherIcons.Code,
    "codepen" to FeatherIcons.Codepen,
    "codesandbox" to FeatherIcons.Codesandbox,
    "coffee" to FeatherIcons.Coffee,
    "columns" to FeatherIcons.Columns,
    "command" to FeatherIcons.Command,
    "compass" to FeatherIcons.Compass,
    "copy" to FeatherIcons.Copy,
    "corner-down-left" to FeatherIcons.CornerDownLeft,
    "corner-down-right" to FeatherIcons.CornerDownRight,
    "corner-left-down" to FeatherIcons.CornerLeftDown,
    "corner-left-up" to FeatherIcons.CornerLeftUp,
    "corner-right-down" to FeatherIcons.CornerRightDown,
    "corner-right-up" to FeatherIcons.CornerRightUp,
    "corner-up-left" to FeatherIcons.CornerUpLeft,
    "corner-up-right" to FeatherIcons.CornerUpRight,
    "cpu" to FeatherIcons.Cpu,
    "credit-card" to FeatherIcons.CreditCard,
    "crop" to FeatherIcons.Crop,
    "crosshair" to FeatherIcons.Crosshair,
    "database" to FeatherIcons.Database,
    "delete" to FeatherIcons.Delete,
    "disc" to FeatherIcons.Disc,
    "divide" to FeatherIcons.Divide,
    "divide-circle" to FeatherIcons.DivideCircle,
    "divide-square" to FeatherIcons.DivideSquare,
    "dollar-sign" to FeatherIcons.DollarSign,
    "download" to FeatherIcons.Download,
    "download-cloud" to FeatherIcons.DownloadCloud,
    "dribbble" to FeatherIcons.Dribbble,
    "droplet" to FeatherIcons.Droplet,
    "edit" to FeatherIcons.Edit,
    "edit-2" to FeatherIcons.Edit2,
    "edit-3" to FeatherIcons.Edit3,
    "external-link" to FeatherIcons.ExternalLink,
    "eye" to FeatherIcons.Eye,
    "eye-off" to FeatherIcons.EyeOff,
    "facebook" to FeatherIcons.Facebook,
    "fast-forward" to FeatherIcons.FastForward,
    "feather" to FeatherIcons.Feather,
    "figma" to FeatherIcons.Figma,
    "file" to FeatherIcons.File,
    "file-minus" to FeatherIcons.FileMinus,
    "file-plus" to FeatherIcons.FilePlus,
    "file-text" to FeatherIcons.FileText,
    "film" to FeatherIcons.Film,
    "filter" to FeatherIcons.Filter,
    "flag" to FeatherIcons.Flag,
    "folder" to FeatherIcons.Folder,
    "folder-minus" to FeatherIcons.FolderMinus,
    "folder-plus" to FeatherIcons.FolderPlus,
    "framer" to FeatherIcons.Framer,
    "frown" to FeatherIcons.Frown,
    "gift" to FeatherIcons.Gift,
    "git-branch" to FeatherIcons.GitBranch,
    "git-commit" to FeatherIcons.GitCommit,
    "git-merge" to FeatherIcons.GitMerge,
    "git-pull-request" to FeatherIcons.GitPullRequest,
    "github" to FeatherIcons.Github,
    "gitlab" to FeatherIcons.Gitlab,
    "globe" to FeatherIcons.Globe,
    "grid" to FeatherIcons.Grid,
    "hard-drive" to FeatherIcons.HardDrive,
    "hash" to FeatherIcons.Hash,
    "headphones" to FeatherIcons.Headphones,
    "heart" to FeatherIcons.Heart,
    "help-circle" to FeatherIcons.HelpCircle,
    "hexagon" to FeatherIcons.Hexagon,
    "home" to FeatherIcons.Home,
    "image" to FeatherIcons.Image,
    "inbox" to FeatherIcons.Inbox,
    "info" to FeatherIcons.Info,
    "instagram" to FeatherIcons.Instagram,
    "italic" to FeatherIcons.Italic,
    "key" to FeatherIcons.Key,
    "layers" to FeatherIcons.Layers,
    "layout" to FeatherIcons.Layout,
    "life-buoy" to FeatherIcons.LifeBuoy,
    "link" to FeatherIcons.Link,
    "link-2" to FeatherIcons.Link2,
    "linkedin" to FeatherIcons.Linkedin,
    "list" to FeatherIcons.List,
    "loader" to FeatherIcons.Loader,
    "lock" to FeatherIcons.Lock,
    "log-in" to FeatherIcons.LogIn,
    "log-out" to FeatherIcons.LogOut,
    "mail" to FeatherIcons.Mail,
    "map" to FeatherIcons.Map,
    "map-pin" to FeatherIcons.MapPin,
    "maximize" to FeatherIcons.Maximize,
    "maximize-2" to FeatherIcons.Maximize2,
    "meh" to FeatherIcons.Meh,
    "menu" to FeatherIcons.Menu,
    "message-circle" to FeatherIcons.MessageCircle,
    "message-square" to FeatherIcons.MessageSquare,
    "mic" to FeatherIcons.Mic,
    "mic-off" to FeatherIcons.MicOff,
    "minimize" to FeatherIcons.Minimize,
    "minimize-2" to FeatherIcons.Minimize2,
    "minus" to FeatherIcons.Minus,
    "minus-circle" to FeatherIcons.MinusCircle,
    "minus-square" to FeatherIcons.MinusSquare,
    "monitor" to FeatherIcons.Monitor,
    "moon" to FeatherIcons.Moon,
    "more-horizontal" to FeatherIcons.MoreHorizontal,
    "more-vertical" to FeatherIcons.MoreVertical,
    "mouse-pointer" to FeatherIcons.MousePointer,
    "move" to FeatherIcons.Move,
    "music" to FeatherIcons.Music,
    "navigation" to FeatherIcons.Navigation,
    "navigation-2" to FeatherIcons.Navigation2,
    "octagon" to FeatherIcons.Octagon,
    "package" to FeatherIcons.Package,
    "paperclip" to FeatherIcons.Paperclip,
    "pause" to FeatherIcons.Pause,
    "pause-circle" to FeatherIcons.PauseCircle,
    "pen-tool" to FeatherIcons.PenTool,
    "percent" to FeatherIcons.Percent,
    "phone" to FeatherIcons.Phone,
    "phone-call" to FeatherIcons.PhoneCall,
    "phone-forwarded" to FeatherIcons.PhoneForwarded,
    "phone-incoming" to FeatherIcons.PhoneIncoming,
    "phone-missed" to FeatherIcons.PhoneMissed,
    "phone-off" to FeatherIcons.PhoneOff,
    "phone-outgoing" to FeatherIcons.PhoneOutgoing,
    "pie-chart" to FeatherIcons.PieChart,
    "play" to FeatherIcons.Play,
    "play-circle" to FeatherIcons.PlayCircle,
    "plus" to FeatherIcons.Plus,
    "plus-circle" to FeatherIcons.PlusCircle,
    "plus-square" to FeatherIcons.PlusSquare,
    "pocket" to FeatherIcons.Pocket,
    "power" to FeatherIcons.Power,
    "printer" to FeatherIcons.Printer,
    "radio" to FeatherIcons.Radio,
    "refresh-ccw" to FeatherIcons.RefreshCcw,
    "refresh-cw" to FeatherIcons.RefreshCw,
    "repeat" to FeatherIcons.Repeat,
    "rewind" to FeatherIcons.Rewind,
    "rotate-ccw" to FeatherIcons.RotateCcw,
    "rotate-cw" to FeatherIcons.RotateCw,
    "rss" to FeatherIcons.Rss,
    "save" to FeatherIcons.Save,
    "scissors" to FeatherIcons.Scissors,
    "search" to FeatherIcons.Search,
    "send" to FeatherIcons.Send,
    "server" to FeatherIcons.Server,
    "settings" to FeatherIcons.Settings,
    "share" to FeatherIcons.Share,
    "share-2" to FeatherIcons.Share2,
    "shield" to FeatherIcons.Shield,
    "shield-off" to FeatherIcons.ShieldOff,
    "shopping-bag" to FeatherIcons.ShoppingBag,
    "shopping-cart" to FeatherIcons.ShoppingCart,
    "shuffle" to FeatherIcons.Shuffle,
    "sidebar" to FeatherIcons.Sidebar,
    "skip-back" to FeatherIcons.SkipBack,
    "skip-forward" to FeatherIcons.SkipForward,
    "slack" to FeatherIcons.Slack,
    "slash" to FeatherIcons.Slash,
    "sliders" to FeatherIcons.Sliders,
    "smartphone" to FeatherIcons.Smartphone,
    "smile" to FeatherIcons.Smile,
    "speaker" to FeatherIcons.Speaker,
    "square" to FeatherIcons.Square,
    "star" to FeatherIcons.Star,
    "stop-circle" to FeatherIcons.StopCircle,
    "sun" to FeatherIcons.Sun,
    "sunrise" to FeatherIcons.Sunrise,
    "sunset" to FeatherIcons.Sunset,
    "tablet" to FeatherIcons.Tablet,
    "tag" to FeatherIcons.Tag,
    "target" to FeatherIcons.Target,
    "terminal" to FeatherIcons.Terminal,
    "thermometer" to FeatherIcons.Thermometer,
    "thumbs-down" to FeatherIcons.ThumbsDown,
    "thumbs-up" to FeatherIcons.ThumbsUp,
    "toggle-left" to FeatherIcons.ToggleLeft,
    "toggle-right" to FeatherIcons.ToggleRight,
    "tool" to FeatherIcons.Tool,
    "trash" to FeatherIcons.Trash,
    "trash-2" to FeatherIcons.Trash2,
    "trello" to FeatherIcons.Trello,
    "trending-down" to FeatherIcons.TrendingDown,
    "trending-up" to FeatherIcons.TrendingUp,
    "triangle" to FeatherIcons.Triangle,
    "truck" to FeatherIcons.Truck,
    "tv" to FeatherIcons.Tv,
    "twitch" to FeatherIcons.Twitch,
    "twitter" to FeatherIcons.Twitter,
    "type" to FeatherIcons.Type,
    "umbrella" to FeatherIcons.Umbrella,
    "underline" to FeatherIcons.Underline,
    "unlock" to FeatherIcons.Unlock,
    "upload" to FeatherIcons.Upload,
    "upload-cloud" to FeatherIcons.UploadCloud,
    "user" to FeatherIcons.User,
    "user-check" to FeatherIcons.UserCheck,
    "user-minus" to FeatherIcons.UserMinus,
    "user-plus" to FeatherIcons.UserPlus,
    "user-x" to FeatherIcons.UserX,
    "users" to FeatherIcons.Users,
    "video" to FeatherIcons.Video,
    "video-off" to FeatherIcons.VideoOff,
    "voicemail" to FeatherIcons.Voicemail,
    "volume" to FeatherIcons.Volume,
    "volume-1" to FeatherIcons.Volume1,
    "volume-2" to FeatherIcons.Volume2,
    "volume-x" to FeatherIcons.VolumeX,
    "watch" to FeatherIcons.Watch,
    "wifi" to FeatherIcons.Wifi,
    "wifi-off" to FeatherIcons.WifiOff,
    "wind" to FeatherIcons.Wind,
    "x" to FeatherIcons.X,
    "x-circle" to FeatherIcons.XCircle,
    "x-octagon" to FeatherIcons.XOctagon,
    "x-square" to FeatherIcons.XSquare,
    "youtube" to FeatherIcons.Youtube,
    "zap" to FeatherIcons.Zap,
    "zap-off" to FeatherIcons.ZapOff,
    "zoom-in" to FeatherIcons.ZoomIn,
    "zoom-out" to FeatherIcons.ZoomOut,
)

/** Todo el set disponible para el selector de icono (IconPickerDialog), en orden alfabético. */
val FEATHER_ICON_NAMES: List<String> = featherByName.keys.sorted()

data class IconCategory(val id: String, val label: String, val icons: List<String>)

/** Las categorías del selector: el catálogo de la web (SymbolCatalog.kt, generado de symbols.ts). */
val ICON_CATEGORIES: List<IconCategory> get() = SYMBOL_CATEGORIES

fun resolveIcon(symbol: String): ImageVector =
    if (symbol.startsWith("mci:")) Icons.Filled.HelpOutline else featherByName[symbol] ?: Icons.Filled.HelpOutline

private val mciFont = FontFamily(Font(R.font.material_community_icons))

/** Código del glifo de un nombre MCI ("food-apple"), leído una sola vez de assets/mci_glyphs.json. */
private object MciGlyphs {
    @Volatile private var map: Map<String, Int>? = null

    fun codeFor(context: Context, name: String): Int? {
        val loaded = map ?: synchronized(this) {
            map ?: run {
                val json = JSONObject(context.assets.open("mci_glyphs.json").bufferedReader().use { it.readText() })
                buildMap { json.keys().forEach { key -> put(key, json.getInt(key)) } }.also { map = it }
            }
        }
        return loaded[name]
    }
}

@Composable
fun AppIcon(symbol: String, size: Dp = 20.dp, tint: Color, modifier: Modifier = Modifier) {
    val code = if (symbol.startsWith("mci:")) MciGlyphs.codeFor(LocalContext.current, symbol.removePrefix("mci:")) else null
    if (code == null) {
        Icon(imageVector = resolveIcon(symbol), contentDescription = null, tint = tint, modifier = modifier.size(size))
        return
    }
    val fontSize = with(LocalDensity.current) { size.toSp() }
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Text(
            text = String(Character.toChars(code)),
            style = TextStyle(
                fontFamily = mciFont,
                fontSize = fontSize,
                lineHeight = fontSize,
                color = tint,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            ),
        )
    }
}
