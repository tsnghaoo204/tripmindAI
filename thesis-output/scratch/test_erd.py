import sys
import os
sys.path.insert(0, 'thesis-output/scripts')
from render_plantuml import render_puml

test_puml = """@startuml test_erd
skinparam linetype ortho
skinparam shadowing false
skinparam defaultFontName Arial
skinparam defaultFontSize 11
skinparam dpi 200

skinparam class {
    BackgroundColor #FFFFFF
    BorderColor #2F5597
    ArrowColor #2F5597
    HeaderBackgroundColor #2F5597
}

entity "users" as users {
  * id : bigint <<PK>>
  --
  * email : varchar(255)
  * password_hash : varchar(72)
  name : varchar(120)
  role : varchar(16)
}

entity "trips" as trips {
  * id : bigint <<PK>>
  --
  * user_id : bigint <<FK>>
  * title : varchar(160)
  start_date : date
  end_date : date
}

users ||--o{ trips : "1..*"
@enduml"""

os.makedirs('thesis-output/diagrams/test', exist_ok=True)
with open('thesis-output/diagrams/test/test.puml', 'w', encoding='utf-8') as f:
    f.write(test_puml)

success = render_puml('thesis-output/diagrams/test/test.puml', 'thesis-output/diagrams/test/test.png')
print('Render result:', success)
