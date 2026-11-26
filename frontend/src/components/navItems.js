import HomeOutlined from '@mui/icons-material/HomeOutlined'
import ReceiptLongOutlined from '@mui/icons-material/ReceiptLongOutlined'
import EventNoteOutlined from '@mui/icons-material/EventNoteOutlined'
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined'
import MoreHorizOutlined from '@mui/icons-material/MoreHorizOutlined'

// ready: false 인 메뉴는 아직 기능이 없으므로 비활성으로만 표시한다.
const navItems = [
  { label: '홈', path: '/', icon: HomeOutlined, ready: true },
  { label: '지출', path: '/finance', icon: ReceiptLongOutlined, ready: false },
  { label: '일정', path: '/planner', icon: EventNoteOutlined, ready: false },
  { label: '학습', path: '/learning', icon: MenuBookOutlined, ready: false },
  { label: '더보기', path: '/more', icon: MoreHorizOutlined, ready: false },
]

export default navItems
